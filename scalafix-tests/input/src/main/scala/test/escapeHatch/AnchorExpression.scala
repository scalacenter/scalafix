/*
rules = [
  "class:scalafix.test.NoDummy"
  Disable
  Disable
]

Disable.symbols = [
  "scala.None"
  "scala.Option.get"
]
*/

// `scalafix:ok` can be used to disable expressions
// it can be attached to an expressions that spans multiple lines
// or inside the first line of the template of an object/class/trait
// at the end of a case or a lambda argument, only the last statement is disabled

package test.escapeHatch

import test.disableSyntax.DisableSyntaxMoreRules.toString

object AnchorExpression {

  val aDummy = 0 // assert: NoDummy

  val bDummy = (
    0,
    1
  ) // scalafix:ok NoDummy

  val cDummy = 0 // assert: NoDummy

  None + "foo" // scalafix:ok Disable.None

  val a: Option[Int] = Some(1)

  (
    null,
    None + "foo",
    a.get
  ) // scalafix:ok Disable.None, Disable.get

  1 match {
    case dDummy => // assert: NoDummy
      println(dDummy) // scalafix:ok NoDummy
  }

  1 match {
    case eDummy => // assert: NoDummy
      println(eDummy) // assert: NoDummy
      println(eDummy) // scalafix:ok NoDummy
  }

  List(1).foreach { fDummy => // assert: NoDummy
    println(fDummy) // scalafix:ok NoDummy
  }

  List(1).foreach { gDummy => // assert: NoDummy
    println(gDummy) // assert: NoDummy
    println(
      gDummy
    ) // scalafix:ok NoDummy
  }

  List(1).foreach(hDummy => // assert: NoDummy
    println(hDummy) // scalafix:ok NoDummy
  )

  a match {
    case None |
        Some(_) => // scalafix:ok Disable.None
  }

  a match {
    case _ => (
      println(None) // the comment below is not attached to the statement
    ) // scalafix:ok Disable.None
  }

  object A {
    object F {
      object Dummy { // scalafix:ok NoDummy
        1
      }
    }
  }
}
