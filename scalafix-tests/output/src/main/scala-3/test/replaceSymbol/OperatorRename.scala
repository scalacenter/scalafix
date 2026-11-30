package test.replaceSymbol

object OperatorRename {
  var x: OperatorLib.type = OperatorLib
  val a: OperatorLib.type = x plus 2
  x += 3
  x ::= 4
}
