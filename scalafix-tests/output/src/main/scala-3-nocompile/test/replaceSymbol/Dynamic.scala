package test.replaceSymbol

object Dynamic {
  val a: Int = DynamicLib.select
  val b: Int = DynamicLib.select("bar")
  val c: Int = DynamicLib.call(1)
  val d: Int = DynamicLib.callNamed(n = 1)
  DynamicLib.update = 2

  val lib: DynamicLib = new DynamicLib
  val e: Int = lib.select
  val f: Int = lib.call(1)
  val g: Int = lib.callNamed(n = 1)
  lib.update = 2
}
