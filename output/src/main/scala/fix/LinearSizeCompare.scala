package fix

import cats.syntax.eq._
import cats.instances.int._

object LinearSizeCompare {
  def comparisons(xs: List[Int]): List[Boolean] = List(
    xs.isEmpty,
    xs.nonEmpty,
    xs.nonEmpty,
    xs.nonEmpty,
    xs.isEmpty,
    xs.isEmpty,
    xs.isEmpty,
    xs.nonEmpty,
    xs.isEmpty,
    xs.nonEmpty,
    xs.isEmpty,
    xs.nonEmpty,
    xs.isEmpty,
  )

  def linear(
      xs: collection.LinearSeq[Int],
      iter: Iterator[Int],
      queue: collection.immutable.Queue[Int],
      generic: Seq[Int],
      iterable: Iterable[Int],
  ): List[Boolean] = List(
    xs.length == 0,
    xs.size > 0,
    iter.size > 0,
    iter.length == 0,
    queue.isEmpty,
    queue.nonEmpty,
    generic.size == 0,
    generic.length > 0,
    iterable.size > 0,
    generic.size === 0,
    generic.length =!= 0,
  )

  private def list(): List[Int] = List(1)
  private val named = List(1)
  val methodResult = list().nonEmpty
  val namedReceiver = named.isEmpty

  private def nested: List[Vector[Int]] = List(Vector(1))
  private def nestedMethod(): List[Vector[Int]] = nested
  private def curried(x: Int)(y: Int): List[Int] = List(x, y)

  def shapes(xs: List[Int], ys: List[Int]): List[Boolean] = List(
    curried(1)(2).nonEmpty,
    (xs ::: ys).isEmpty,
    xs.nonEmpty,
    xs.nonEmpty,
    !(xs.nonEmpty),
    xs.size /* kept */ > 0,
    nested(0).size == 0,
    nestedMethod()(0).size == 0,
  )

  def other(
      vector: Vector[Int],
      indexed: IndexedSeq[Int],
      array: Array[Int],
      arraySeq: collection.mutable.ArraySeq[Int],
      hashMap: collection.immutable.HashMap[Int, Int],
      hashSet: collection.immutable.HashSet[Int],
      map: Map[Int, Int],
      set: Set[Int],
      mutableMap: collection.mutable.HashMap[Int, Int],
      mutableSet: collection.mutable.HashSet[Int],
      string: String,
      javaList: java.util.ArrayList[Int],
      file: java.io.File,
      xs: List[Int],
      n: Int,
      vectors: List[Vector[Int]],
      lists: Vector[List[Int]],
  ): List[Boolean] = List(
    vectors(0).size == 0,
    vectors.apply(0).length > 0,
    lists(0).size == 0,
    vector.size == 0,
    vector.length > 0,
    indexed.length == 0,
    array.size == 0,
    array.length > 0,
    arraySeq.size == 0,
    arraySeq.length > 0,
    hashMap.size == 0,
    hashSet.size == 0,
    map.size == 0,
    set.size == 0,
    mutableMap.size == 0,
    mutableSet.size == 0,
    string.length > 0,
    javaList.size() == 0,
    javaList.size == 0,
    file.length() == 0,
    file.length == 0,
    n - xs.length > 0,
    xs.size == 1,
    xs.length > 1,
    xs.size >= 0,
  )

  val text = "xs.length > 0" // xs.length > 0
}
