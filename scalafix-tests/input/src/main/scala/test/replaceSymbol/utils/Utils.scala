/*
rules = []
patches.replaceSymbols = [
  { from = "test.replaceSymbol.utils"
    to = "test.replaceSymbol.util" }
]
 */
package test.replaceSymbol.utils

import test.replaceSymbol.utils.Utils.a

object Utils {
  val a: Int = x
}

object UtilsUser {
  val b: Int = a
}
