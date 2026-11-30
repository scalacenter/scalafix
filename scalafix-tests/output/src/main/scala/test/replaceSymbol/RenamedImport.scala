package test.replaceSymbol

object RenamedImport {
  import test.replaceSymbol.OtherLib.{Matchers => M}

  val a: M = M.empty
  val b: M = new M
}
