package test.replaceSymbol

object Dynamic {
  val a: Int = DynamicLib.foo
  val b: Int = DynamicLib.select("bar")
  val c: Int = DynamicLib.foo(1)
  val d: Int = DynamicLib.foo(n = 1)
  DynamicLib.foo = 2

  val lib: DynamicLib = new DynamicLib
  val e: Int = lib.foo
  val f: Int = lib.foo(1)
  val g: Int = lib.foo(n = 1)
  lib.foo = 2
}
