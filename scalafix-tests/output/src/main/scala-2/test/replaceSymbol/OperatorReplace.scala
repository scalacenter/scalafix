package test.replaceSymbol

import test.replaceSymbol.OperatorLib.{plus, prepend}
object OperatorReplace {
  var x: OperatorLib.type = OperatorLib
  val a: OperatorLib.type = x plus 2
  x plus 3
  x prepend 4
}
