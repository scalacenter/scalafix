package test.replaceSymbol

object OperatorRename {
  var x: OperatorLib.type = OperatorLib
  val a: OperatorLib.type = x plus 2
  x plus 3
  x prepend 4
}
