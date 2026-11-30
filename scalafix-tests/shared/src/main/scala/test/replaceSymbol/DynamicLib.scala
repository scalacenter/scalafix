package test.replaceSymbol

import scala.language.dynamics

class DynamicLib extends scala.Dynamic {
  def selectDynamic(name: String): Int = name.length
  def applyDynamic(name: String)(args: Int*): Int = name.length + args.length
  def applyDynamicNamed(name: String)(args: (String, Int)*): Int =
    name.length + args.length
  def updateDynamic(name: String)(value: Int): Unit =
    println(s"$name = $value")
  def select(name: String): Int = name.length
}

object DynamicLib extends DynamicLib
