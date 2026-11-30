package test.replaceSymbol

object Dynamic {
  val a: Int = select.foo
  val b: Int = DynamicLib.select("bar")
  val c: Int = call.foo(1)
  val d: Int = callNamed.foo(n = 1)
  update.foo = 2

  val lib: DynamicLib = new DynamicLib
  val e: Int = select.foo
  val f: Int = call.foo(1)
  val g: Int = callNamed.foo(n = 1)
  update.foo = 2
}
