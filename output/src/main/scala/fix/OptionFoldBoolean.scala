package fix

object OptionFoldBoolean {
  val opt: Option[Int] = Some(1)

  val exists = opt.exists(_ > 0)
  val forall = opt.forall(_ > 0)
  val block = opt.exists { i =>
    i > 0
  }
  val typed = opt.exists(_ > 0)
  val chained = opt.map(_ + 1).forall(_ > 0)
  val commented = opt.fold(/* empty means no match */ false)(_ > 0)

  val namedPredicate = opt.fold(false)(f = _ > 0)
  val widened = opt.fold[Any](false)(_ + 1)
  val number = opt.fold(0)(_ + 1)
  val named = opt.fold(exists)(_ > 0)
  val either = (Right(1): Either[Int, Int]).fold(_ => false, _ > 0)
  val string = "opt.fold(false)(_ > 0)"
}
