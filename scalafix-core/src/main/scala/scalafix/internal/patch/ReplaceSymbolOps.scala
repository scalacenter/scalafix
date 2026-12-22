package scalafix.internal.patch

import scala.annotation.tailrec

import scala.meta._

import scalafix.internal.util.ImporterOps._
import scalafix.internal.util.SymbolOps
import scalafix.internal.util.SymbolOps.Root
import scalafix.internal.util.SymbolOps.SignatureName
import scalafix.patch.Patch
import scalafix.patch.Patch.internal.ReplaceSymbol
import scalafix.syntax._
import scalafix.v0._

object ReplaceSymbolOps {
  private object Select {
    def unapply(arg: Ref): Option[(Ref, Name)] = arg match {
      case Term.Select(a: Ref, b) => Some(a -> b)
      case Type.Select(a, b) => Some(a -> b)
      case _ => None
    }
  }

  @tailrec
  private def extractImports(stats: List[Stat]): Seq[Import] = stats match {
    case (p: Pkg) :: Nil => extractImports(p.body.stats)
    case _ => stats.collect { case i: Import => i }
  }

  private def getNamesOfExplicitlyImportedSymbols(
      tree: Tree,
      isMoved: Name => Boolean
  ): Set[String] = {
    val globalImports = tree match {
      case t: Pkg => extractImports(t.body.stats)
      case t: Source => extractImports(t.stats)
      case _ => Nil
    }

    // pre-compute global imported symbols for O(1) collision detection
    // since ctx.addGlobalImport adds imports at global scope
    // exclude names whose symbols are being moved, as those imports
    // will be removed and should not count as collisions
    globalImports.flatMap { importStat =>
      importStat.importers.flatMap { importer =>
        importer.values.collect {
          case Importee.Name(name) if !isMoved(name) => name.value
          case Importee.Rename(_, rename) => rename.value
        }
      }
    }.toSet
  }

  @tailrec
  private def getName(sym: Symbol): String = sym match {
    case sym: Symbol.Global =>
      val sig = sym.signature
      val sigName = sig.name
      val isPkgObj = sig.isInstanceOf[Signature.Term] && sigName == "package"
      if (isPkgObj) getName(sym.owner) else sigName
    case _ => null
  }

  def naiveMoveSymbolPatch(
      moveSymbols: Seq[ReplaceSymbol]
  )(implicit ctx: RuleCtx, index: SemanticdbIndex): Patch = {
    if (moveSymbols.isEmpty) return Patch.empty

    val moves: Map[String, Symbol.Global] =
      moveSymbols.iterator.flatMap {
        case ReplaceSymbol(
              term @ Symbol.Global(_, Signature.Method(_, _)),
              to
            ) =>
          (term.syntax -> to) :: Nil
        case ReplaceSymbol(
              term @ Symbol.Global(qual, Signature.Term(name)),
              to
            ) =>
          (term.syntax -> to) ::
            (Symbol.Global(qual, Signature.Type(name)).syntax -> to) ::
            Nil
        case _ => Nil
      }.toMap

    lazy val globalImportedNames =
      getNamesOfExplicitlyImportedSymbols(ctx.tree, Move.unapply(_).isDefined)
    @annotation.nowarn("msg=Exhaustivity|match may not be exhaustive")
    def loop(ref: Ref, sym: Symbol, isImport: Boolean): (Patch, Symbol) = {
      (ref, sym) match {
        // same length
        case (a @ Name(_), Symbol.Global(Symbol.None, SignatureName(b))) =>
          ctx.replaceTree(a, b) -> Symbol.None
        // ref is shorter
        case (a @ Name(_), sym @ Symbol.Global(_, SignatureName(b))) =>
          if (isImport) {
            val qual = SymbolOps.toTermRef(sym)
            ctx.replaceTree(a, qual.syntax) -> Symbol.None
          } else {
            ctx.replaceTree(a, b) -> sym
          }
        // ref is longer
        case (
              Select(qual, Name(_)),
              Symbol.Global(Symbol.None, SignatureName(b))
            ) =>
          ctx.replaceTree(qual, b) -> Symbol.None
        // recurse
        case (
              Select(qual: Ref, a @ Name(_)),
              Symbol.Global(symQual, SignatureName(b))
            ) =>
          val (patch, toImport) = loop(qual, symQual, isImport)
          (patch + ctx.replaceTree(a, b)) -> toImport
      }
    }
    object Moved {
      def unapply(arg: Symbol): Option[Symbol.Global] = {
        moves.get(arg.syntax).orElse(moves.get(arg.normalized.syntax))
      }
    }
    object Move {
      def unapply(name: Name): Option[Symbol.Global] = {
        def isSetter(sn: String): Boolean = // `x_=` is written `x` in `x = 1`
          (sn.length == name.value.length + 2) && sn.endsWith("_=")
        val syms = name.symbol match {
          case Some(Symbol.Multi(syms)) => syms
          case Some(sym) => sym :: Nil
          case _ => Nil
        }
        val iter = syms.iterator.flatMap { sym =>
          val symName = getName(sym)
          if ((null eq symName) || !symName.startsWith(name.value)) None
          else if (symName.length == name.value.length) Moved.unapply(sym)
          else if (isSetter(symName)) Moved.unapply(sym).map { out =>
            val outName = out.signature.name.stripSuffix("_=")
            Symbol.Global(out.owner, Signature.Term(outName))
          }
          else None
        }
        if (iter.isEmpty) None else Some(iter.next())
      }
    }
    val patches = ctx.tree.collect { case n @ Move(to) =>
      // was this written as `to = "blah"` instead of `to = _root_.blah`
      val isSelected = to match {
        case Root(_) => false
        case _ => true
      }
      n.parent match {
        case Some(i @ Importee.Name(_)) =>
          ctx.removeImportee(i)
        case Some(i @ Importee.Rename(name, rename)) =>
          importerOf(i) match {
            case Some(importer) =>
              val ref = SymbolOps.toTermRef(to.owner)
              if (importer.values.lengthCompare(1) == 0)
                Patch.replaceTree(importer.ref, ref.syntax) +
                  Patch.replaceTree(name, to.signature.name)
              else {
                val imp = Importee.Rename(Term.Name(to.signature.name), rename)
                Patch.removeImportee(i) +
                  Patch.addGlobalImport(ref.importer(imp))
              }
            case _ => Patch.empty
          }
        case Some(parent @ Select(_, `n`)) if isSelected =>
          val (patch, imp) =
            loop(parent, to, isImport = n.parents.exists(_.is[Import]))
          ctx.addGlobalImport(imp) + patch
        case Some(_) =>
          lazy val mayCauseCollision =
            globalImportedNames.contains(to.signature.name)
          val addImport =
            if (n.isDefinition || mayCauseCollision) Patch.empty
            else ctx.addGlobalImport(to)
          if (mayCauseCollision)
            addImport + ctx.replaceTree(n, SymbolOps.toTermRef(to).syntax)
          else
            addImport + ctx.replaceTree(n, to.signature.name)
        case _ =>
          Patch.empty
      }
    }
    patches.asPatch
  }
}
