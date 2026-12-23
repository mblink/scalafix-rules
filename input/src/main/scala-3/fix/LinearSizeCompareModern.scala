/*
rule = LinearSizeCompare
*/
package fix

object LinearSizeCompareModern {
  def comparisons(
      lazyList: LazyList[Int],
      view: collection.View[Int],
      arraySeq: collection.immutable.ArraySeq[Int],
  ): List[Boolean] = List(
    lazyList.size == 0,/* assert: LinearSizeCompare
    ^^^^^^^^^^^^^^^^^^
  Use `isEmpty` because computing this collection's size can be O(n) */
    lazyList.length != 0,/* assert: LinearSizeCompare
    ^^^^^^^^^^^^^^^^^^^^
  Use `nonEmpty` because computing this collection's size can be O(n) */
    view.size == 0,/* assert: LinearSizeCompare
    ^^^^^^^^^^^^^^
  Use `isEmpty` because computing this collection's size can be O(n) */
    arraySeq.size == 0,
    arraySeq.length > 0,
  )

  extension (x: Int) def items: List[Iterable[Int]] = List(List(x))

  def indexedExtension(x: Int): Boolean = x.items(0).size == 0/* assert: LinearSizeCompare
                                          ^^^^^^^^^^^^^^^^^^^^
  Use `isEmpty` because computing this collection's size can be O(n) */
  def keywordAfter(xs: List[Int]): Int = if xs.size.==(0)then 1 else 2/* assert: LinearSizeCompare
                                            ^^^^^^^^^^^^^
  Use `isEmpty` because computing this collection's size can be O(n) */

  def indexed(i: Int): List[Int] = List(i)
  given Conversion[Int => List[Int], List[Int]] = _(0)
  extension (f: Int => List[Int]) def isEmpty: Boolean = false

  def convertedFunction: Boolean = indexed.length == 0/* assert: LinearSizeCompare
                                   ^^^^^^^^^^^^^^^^^^^
  Use `isEmpty` because computing this collection's size can be O(n) */

  val %% : List[Int] = List(1)
  val afterOperator: Boolean =0 < %%.size/* assert: LinearSizeCompare
                              ^^^^^^^^^^^
  Use `nonEmpty` because computing this collection's size can be O(n) */

  // No result type, because scalafix-testkit drops the quote mark from the output
  def quoted(using q: scala.quoted.Quotes) =
    (q, '{ (xs: List[Int]) => xs.size > 0 })/* assert: LinearSizeCompare
                              ^^^^^^^^^^^
  Use `nonEmpty` because computing this collection's size can be O(n) */
}
