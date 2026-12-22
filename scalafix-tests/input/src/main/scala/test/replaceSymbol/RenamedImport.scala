/*
rules = []
patches.replaceSymbols = [
  { from = "test.replaceSymbol.RenamedImportLib.Matchers"
    to = "test.replaceSymbol.OtherLib.Matchers" }
]
 */
package test.replaceSymbol

object RenamedImport {
  import RenamedImportLib.{Matchers => M}

  val a: M = M.empty
  val b: M = new M
}
