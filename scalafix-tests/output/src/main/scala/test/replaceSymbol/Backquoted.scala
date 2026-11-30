package test.replaceSymbol

object Backquoted {
  import BackquotedLib._

  val a: Int = kind(1)
  val b: Int = BackquotedLib.kind(2)
}
