/*
rule = OptionFoldBoolean
*/
package fix

object OptionFoldBoolean {
  val opt: Option[Int] = Some(1)

  val exists = opt.fold(false)(_ > 0)// assert: OptionFoldBoolean
  val forall = opt.fold(true)(_ > 0)// assert: OptionFoldBoolean
  val block = opt.fold(false) { i =>// assert: OptionFoldBoolean
    i > 0
  }
  val typed = opt.fold[Boolean](false)(_ > 0)// assert: OptionFoldBoolean
  val chained = opt.map(_ + 1).fold(true)(_ > 0)// assert: OptionFoldBoolean
  val commented = opt.fold(/* empty means no match */ false)(_ > 0)// assert: OptionFoldBoolean

  val namedPredicate = opt.fold(false)(f = _ > 0)
  val widened = opt.fold[Any](false)(_ + 1)
  val number = opt.fold(0)(_ + 1)
  val named = opt.fold(exists)(_ > 0)
  val either = (Right(1): Either[Int, Int]).fold(_ => false, _ > 0)
  val string = "opt.fold(false)(_ > 0)"
}
