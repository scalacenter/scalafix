/*
rules = DisableSyntax
DisableSyntax.keywords = [forSome]
 */
package test.disableSyntax

object DisableSyntaxForSome {
  def f(x: List[T] forSome { type T }): Int = 1 /* assert: DisableSyntax.forSome
                   ^^^^^^^
forSome is disabled
   */
}
