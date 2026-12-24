package scalafix.tests.core

import java.nio.file.Paths

import scala.meta.Name
import scala.meta.Source
import scala.meta.Tree
import scala.meta.XtensionCollectionLikeUI
import scala.meta.XtensionDialectApply
import scala.meta.XtensionParseDialectInput
import scala.meta.XtensionParseInputLike
import scala.meta.inputs.Input
import scala.meta.parsers.Parse

import org.scalatest.funsuite.AnyFunSuite
import scalafix.internal.config.ScalafixConfig
import scalafix.internal.diff.DiffDisable
import scalafix.internal.diff.EmptyDiff
import scalafix.internal.diff.NewFile
import scalafix.internal.patch.EscapeHatch
import scalafix.internal.v0.LegacyRuleCtx
import scalafix.internal.v1.LazyValue
import scalafix.patch.Patch
import scalafix.rule.RuleName
import scalafix.v0.SemanticdbIndex
import scalafix.v1.Diagnostic
import scalafix.v1.SyntacticDocument
import scalafix.v1.XtensionSeqPatch

class EscapeHatchSuite extends AnyFunSuite {

  private val noEscapes = Input.String(
    """object Foo"""
  )
  private val scalafixOk = Input.String(
    """
      |object Foo // scalafix:ok
    """.stripMargin
  )
  private val scalafixOnOff = Input.String(
    """
      |// scalafix:off
      |object Foo
      |// scalafix:on
    """.stripMargin
  )
  private val suppressWarnings = Input.String(
    """
      |@SuppressWarnings(Array("all"))
      |object Foo
    """.stripMargin
  )

  private class DontTouchMe(who: String) extends RuntimeException(who)
  private lazy val untouchableTree: LazyValue[Tree] =
    LazyValue.later(() => throw new DontTouchMe("tree"))

  test(
    "`apply` should not evaluate tree nor associated comments if escapes are not found"
  ) {
    EscapeHatch(noEscapes, untouchableTree, EmptyDiff)
  }

  test(
    "`apply` should evaluate tree and associated comments if 'scalafix:ok' is found"
  ) {
    intercept[DontTouchMe] {
      EscapeHatch(scalafixOk, untouchableTree, EmptyDiff)
    }
  }

  test("`apply` should evaluate tree if 'scalafix:on|off' is found") {
    val (input, tree) = params(scalafixOnOff)

    intercept[DontTouchMe] {
      EscapeHatch(input, untouchableTree, EmptyDiff)
    }
    EscapeHatch(
      input,
      tree,
      EmptyDiff
    ) // should not touch comments
  }

  test("`apply` should evaluate tree if `@SuppressWarnings` is found") {
    val (input, tree) = params(suppressWarnings)

    intercept[DontTouchMe] {
      EscapeHatch(input, untouchableTree, EmptyDiff)
    }
    EscapeHatch(
      input,
      tree,
      EmptyDiff
    ) // should not touch comments
  }

  test(
    "`isEmpty` should not evaluate tree nor associated comments if escapes are not found"
  ) {
    assert(
      EscapeHatch(
        noEscapes,
        untouchableTree,
        EmptyDiff
      ).isEmpty
    )
  }

  test(
    "`filter` should not evaluate tree nor associated comments if no escapes are found"
  ) {
    val input = noEscapes
    val doc = SyntacticDocument(
      input,
      untouchableTree,
      EmptyDiff,
      ScalafixConfig.default
    )
    implicit val ctx = new LegacyRuleCtx(doc)
    implicit val idx = SemanticdbIndex.empty
    val patches = Map(RuleName("foo") -> Patch.empty)
    val hatch =
      EscapeHatch(input, untouchableTree, EmptyDiff)

    assert(hatch.filter(patches) == (List(Patch.empty), Nil))
  }

  test("should be empty if file contains no escapes nor git diffs") {
    val (input, tree) = params(noEscapes)
    val hatch = EscapeHatch(input, tree, EmptyDiff)

    assert(hatch.isEmpty)
  }

  test("should not be empty if file contains 'scalafix:ok'") {
    val (input, tree) = params(scalafixOk)
    val hatch = EscapeHatch(input, tree, EmptyDiff)

    assert(!hatch.isEmpty)
  }

  test("should not be empty if file contains 'scalafix:on|off'") {
    val (input, tree) = params(scalafixOnOff)
    val hatch = EscapeHatch(input, tree, EmptyDiff)

    assert(!hatch.isEmpty)
  }

  test("should not be empty if file contains `@SuppressWarnings`") {
    val (input, tree) = params(suppressWarnings)
    val hatch = EscapeHatch(input, tree, EmptyDiff)

    assert(!hatch.isEmpty)
  }

  test("should not be empty if file contains `@SuppressWarnings` given") {
    val input = Input.String(
      """|@SuppressWarnings(Array("all"))
        |given Foo = foo
        |""".stripMargin
    )
    val tree = implicitly[Parse[Source]]
      .apply(
        input,
        scala.meta.dialects.Scala3
      )
      .get
    val hatch = EscapeHatch(input, LazyValue.now(tree), EmptyDiff)
    assert(!hatch.isEmpty)
  }

  test("should not be empty if there are git diffs") {
    val (input, tree) = params(noEscapes)
    val diff = DiffDisable(List(NewFile(Paths.get("foo"))))
    val hatch = EscapeHatch(input, tree, diff)

    assert(!hatch.isEmpty)
  }

  test("FullDiffDisable with no new/modified files cannot skip (#2505)") {
    val diff = DiffDisable(Nil)
    assert(!diff.canSkip)
    assert(diff.isDisabled(Input.String("object Untouched")))
    val (input, tree) = params(noEscapes)
    val hatch = EscapeHatch(input, tree, diff)
    assert(!hatch.isEmpty)
  }

  test("'scalafix:ok' should only apply to the last statement (#2101)") {
    val input = Input.String(
      """|type A[X] = X match
        |  case foo => // reported
        |    foo // scalafix:ok
        |
        |val b = bar { (x: foo) ?=> // reported
        |  foo // scalafix:ok
        |}
        |
        |val c = bar { [X <: foo] => (x: X) => // reported
        |  foo // scalafix:ok
        |}
        |
        |val d = bar: (x: foo) => // reported
        |  foo // scalafix:ok
        |""".stripMargin
    )
    val tree: Source =
      scala.meta.dialects.Scala3(input).parse[Source].get
    val doc = SyntacticDocument(
      input,
      LazyValue.now(tree),
      EmptyDiff,
      ScalafixConfig.default
    )
    implicit val ctx = new LegacyRuleCtx(doc)
    implicit val idx = SemanticdbIndex.empty
    val lints = tree.collect { case t @ Name("foo") =>
      Patch.lint(Diagnostic("foo", "don't use foo", t.pos))
    }
    val hatch = EscapeHatch(input, LazyValue.now(tree), EmptyDiff)
    val (_, diagnostics) =
      hatch.filter(Map(RuleName("NoFoo") -> lints.asPatch))

    assert(diagnostics.map(_.position.startLine) == List(1, 4, 8, 12))
  }

  private def params(
      input: Input
  ): (Input, LazyValue[Tree]) = {
    val tree = input.parse[Source].get
    (input, LazyValue.now(tree))
  }
}
