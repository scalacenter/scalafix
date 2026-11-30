package test.replaceSymbol

import test.replaceSymbol.OtherLib.Matchers
object RenamedImport {
  import test.replaceSymbol.OtherLib.{Matchers => M}

  val a: Matchers = Matchers.empty
  val b: Matchers = new M
}
