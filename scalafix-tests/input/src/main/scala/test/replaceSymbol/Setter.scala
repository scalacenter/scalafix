/*
rules = []
patches.replaceSymbols = [
  { from = "test/replaceSymbol/Setter.x()."
    to = "y" }
  { from = "test/replaceSymbol/Setter.`x_=`()."
    to = "`y_=`" }
]
 */
package test.replaceSymbol

object Setter {
  var x: Int = 1
  x = 2
  Setter.x = 3
  x += 4
}
