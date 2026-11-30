package test.replaceSymbol

object OperatorLib {
  var n: Int = 1
  def +(m: Int): OperatorLib.type = plus(m)
  def ::(m: Int): OperatorLib.type = prepend(m)
  def plus(m: Int): OperatorLib.type = { n += m; this }
  def prepend(m: Int): OperatorLib.type = { n *= m; this }
}
