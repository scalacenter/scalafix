/*
rules = []
patches.replaceSymbols = [
  { from = "test.replaceSymbol.OperatorLib.`+`"
    to = "test.replaceSymbol.OperatorLib.plus" }
  { from = "test.replaceSymbol.OperatorLib.`::`"
    to = "test.replaceSymbol.OperatorLib.prepend" }
]
 */
package test.replaceSymbol

object OperatorReplace {
  var x: OperatorLib.type = OperatorLib
  val a: OperatorLib.type = x + 2
  x += 3
  x ::= 4
}
