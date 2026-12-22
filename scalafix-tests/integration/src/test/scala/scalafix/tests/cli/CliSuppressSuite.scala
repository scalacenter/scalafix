package scalafix.tests.cli

import scala.meta.Defn
import scala.meta.Lit
import scala.meta.XtensionCollectionLikeUI

import scalafix.patch.Patch
import scalafix.v0.LintCategory
import scalafix.v1.SyntacticDocument
import scalafix.v1.SyntacticRule
import scalafix.v1.XtensionSeqPatch

class NoVars extends SyntacticRule("NoVars") {

  override def fix(implicit doc: SyntacticDocument): Patch = {
    val error = LintCategory.error("No vars!")
    doc.tree.collect { case v: Defn.Var =>
      Patch.lint(error.at("no vars", v.pos))
    }.asPatch
  }
}

class NoInts extends SyntacticRule("NoInts") {
  override def fix(implicit doc: SyntacticDocument): Patch = {
    val error = LintCategory.error("No ints!")
    doc.tree.collect { case i @ Lit.Int(_) =>
      Patch.lint(error.at("no ints", i.pos))
    }.asPatch
  }
}

class CliSuppressSuite extends BaseCliSuite {
  checkSuppress(
    name = "suppress vars",
    originalFile = """
      |object A {
      |  var a = 1
      |}
                   """.stripMargin,
    rule = "scala:scalafix.tests.cli.NoVars",
    expectedFile = """
      |object A {
      |  var/* scalafix:ok */ a = 1
      |}
                   """.stripMargin
  )

  checkSuppress(
    name = "suppress int",
    originalFile = """
      |object A {
      |  var a = 1
      |}
                   """.stripMargin,
    rule = "scala:scalafix.tests.cli.NoInts",
    expectedFile = """
      |object A {
      |  var a = 1/* scalafix:ok */
      |}
                   """.stripMargin
  )

  checkSuppress(
    name = "don't suppress unused suppression",
    originalFile = """
      |object A {
      |  def a = "" /* scalafix:ok */
      |}
                   """.stripMargin,
    rule = "scala:scalafix.tests.cli.NoInts",
    expectedFile = """
      |object A {
      |  def a = "" /* scalafix:ok */
      |}
                   """.stripMargin
  )

  checkSuppress(
    name = "suppress int but not unused suppressions",
    originalFile = """
      |object A {
      |  var a = 1
      |  val b = "" // scalafix:ok NoInts
      |  @SuppressWarnings(Array("scalafix:NoInts"))
      |  val c = ""
      |  // scalafix:off NoInts
      |  val d = ""
      |  // scalafix:on NoInts
      |}
                   """.stripMargin,
    rule = "scala:scalafix.tests.cli.NoInts",
    expectedFile = """
      |object A {
      |  var a = 1/* scalafix:ok */
      |  val b = "" // scalafix:ok NoInts
      |  @SuppressWarnings(Array("scalafix:NoInts"))
      |  val c = ""
      |  // scalafix:off NoInts
      |  val d = ""
      |  // scalafix:on NoInts
      |}
                   """.stripMargin
  )
}
