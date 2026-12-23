/*
rule = OptionFoldBoolean
*/
package fix

object OptionFoldBooleanInferred {
  val opt: Option[Int] = Some(1)

  val union = opt.fold(false)(_ => "yes")
}
