package fix

object LinearSizeCompareGenericOff {
  def comparisons(list: List[Int], seq: Seq[Int], iterable: Iterable[Int]): List[Boolean] = List(
    list.isEmpty,
    seq.size == 0,
    iterable.size > 0,
  )
}
