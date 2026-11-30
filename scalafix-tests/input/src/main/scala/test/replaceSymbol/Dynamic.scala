/*
rules = []
patches.replaceSymbols = [
  { from = "test/replaceSymbol/DynamicLib#selectDynamic()."
    to = "select" }
  { from = "test/replaceSymbol/DynamicLib#applyDynamic()."
    to = "call" }
  { from = "test/replaceSymbol/DynamicLib#applyDynamicNamed()."
    to = "callNamed" }
  { from = "test/replaceSymbol/DynamicLib#updateDynamic()."
    to = "update" }
]
 */
package test.replaceSymbol

object Dynamic {
  val a: Int = DynamicLib.foo
  val b: Int = DynamicLib.selectDynamic("bar")
  val c: Int = DynamicLib.foo(1)
  val d: Int = DynamicLib.foo(n = 1)
  DynamicLib.foo = 2

  val lib: DynamicLib = new DynamicLib
  val e: Int = lib.foo
  val f: Int = lib.foo(1)
  val g: Int = lib.foo(n = 1)
  lib.foo = 2
}
