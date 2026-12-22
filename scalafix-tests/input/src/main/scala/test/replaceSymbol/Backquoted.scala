/*
rules = []
patches.replaceSymbols = [
  { from = "test/replaceSymbol/BackquotedLib.`type`()."
    to = "kind" }
]
 */
package test.replaceSymbol

object Backquoted {
  import BackquotedLib._

  val a: Int = `type`(1)
  val b: Int = BackquotedLib.`type`(2)
}
