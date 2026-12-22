/*
rules = []
patches.replaceSymbols = [
  { from = "test/replaceSymbol/OperatorLib.`+`()."
    to = "plus" }
  { from = "test/replaceSymbol/OperatorLib.`::`()."
    to = "prepend" }
]
 */
package test.replaceSymbol

object OperatorRename {
  var x: OperatorLib.type = OperatorLib
  val a: OperatorLib.type = x + 2
  x += 3
  x ::= 4
}
