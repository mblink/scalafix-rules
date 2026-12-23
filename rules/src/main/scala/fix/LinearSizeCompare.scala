package fix

import metaconfig.{ConfDecoder, Configured}
import metaconfig.generic.{deriveDecoder, deriveSurface, Surface}
import scala.annotation.tailrec
import scalafix.v1._
import scala.meta._

case class LinearSizeCompareConfig(reportGenericSeq: Boolean)

object LinearSizeCompareConfig {
  lazy val default: LinearSizeCompareConfig = LinearSizeCompareConfig(reportGenericSeq = true)

  implicit val surface: Surface[LinearSizeCompareConfig] = deriveSurface
  implicit val decoder: ConfDecoder[LinearSizeCompareConfig] = deriveDecoder(default)
}

object LinearSizeCompare {
  private val linearMethods = SymbolMatcher.exact(
    "scala/collection/LinearSeqOptimized#length().",
    "scala/collection/LinearSeqOps#length().",
    "scala/collection/Iterator#length().",
    "scala/collection/immutable/List#length().",
    "scala/collection/immutable/Queue#length().",
    "scala/collection/immutable/Stream#length().",
  )

  private val receiverDependentMethods = SymbolMatcher.exact(
    "scala/collection/SeqLike#length().",
    "scala/collection/SeqLike#size().",
    "scala/collection/SeqOps#length().",
    "scala/collection/SeqOps#size().",
    "scala/collection/TraversableOnce#size().",
    "scala/collection/IterableOnceOps#size().",
  )

  private val linearReceivers = SymbolMatcher.exact(
    "scala/collection/Iterator#",
    "scala/collection/LinearSeq#",
    "scala/collection/View#",
    "scala/collection/immutable/LazyList#",
    "scala/collection/immutable/LinearSeq#",
    "scala/collection/immutable/List#",
    "scala/collection/immutable/Queue#",
    "scala/collection/immutable/Stream#",
    "scala/collection/mutable/LinearSeq#",
    "scala/package.Iterator#",
    "scala/package.LazyList#",
    "scala/package.List#",
    "scala/package.Stream#",
  )

  private val genericReceivers = SymbolMatcher.exact(
    "scala/collection/Iterable#",
    "scala/collection/Seq#",
    "scala/collection/immutable/Iterable#",
    "scala/collection/immutable/Seq#",
    "scala/collection/mutable/Iterable#",
    "scala/collection/mutable/Seq#",
    "scala/package.Iterable#",
    "scala/package.Seq#",
  )

  private val strictReceivers = SymbolMatcher.exact(
    "scala/collection/immutable/List#",
    "scala/collection/immutable/Queue#",
    "scala/package.List#",
  )

  private val intComparisons = Set("==", "!=", "<", "<=", ">", ">=")

  private sealed abstract class EmptinessCheck(val method: String)
  private case object IsEmpty extends EmptinessCheck("isEmpty")
  private case object NonEmpty extends EmptinessCheck("nonEmpty")

  private case class UseEmptinessCheck(position: Position, check: EmptinessCheck) extends Diagnostic {
    override def message: String = s"Use `${check.method}` because computing this collection's size can be O(n)"
  }
}

class LinearSizeCompare(config: LinearSizeCompareConfig) extends SemanticRule("LinearSizeCompare") {
  import LinearSizeCompare._

  def this() = this(LinearSizeCompareConfig.default)

  override def withConfiguration(config: Configuration): Configured[Rule] =
    config.conf.getOrElse("LinearSizeCompare")(this.config).map(new LinearSizeCompare(_))

  @tailrec private def appliedFunction(fun: Term): Term =
    fun match {
      case t: Term.Apply => appliedFunction(t.fun)
      case t: Term.ApplyType => appliedFunction(t.fun)
      case t => t
    }

  private def receiverType(receiver: Term)(implicit doc: SemanticDocument): Option[Symbol] =
    receiver match {
      case _: Term.Apply | _: Term.ApplyType =>
        appliedFunction(receiver).symbol.info.map(_.signature).collect {
          case MethodSignature(_, _, TypeRef(_, symbol, _)) => symbol
        }
      case t =>
        t.symbol.info.map(_.signature).collect {
          case ValueSignature(TypeRef(_, symbol, _)) => symbol
          case ValueSignature(ByNameType(TypeRef(_, symbol, _))) => symbol
          case MethodSignature(_, _, TypeRef(_, symbol, _)) => symbol
        }
    }

  private def hasLinearSize(receiver: Term, method: Symbol)(implicit doc: SemanticDocument): Boolean =
    linearMethods.matches(method) ||
      (receiverDependentMethods.matches(method) && receiverType(receiver).exists { tpe =>
        linearReceivers.matches(tpe) || (config.reportGenericSeq && genericReceivers.matches(tpe))
      })

  private def replacement(op: Term.Name, bound: Int, sizeOnLeft: Boolean)(implicit doc: SemanticDocument): Option[EmptinessCheck] =
    (op.value, bound, sizeOnLeft) match {
      case ("==", 0, _) | ("<=", 0, true) | (">=", 0, false) | ("<", 1, true) | (">", 1, false) => Some(IsEmpty)
      case ("!=", 0, _) | (">", 0, true) | ("<", 0, false) | (">=", 1, true) | ("<=", 1, false) => Some(NonEmpty)
      case ("===", 0, _) if op.symbol.value == "cats/syntax/EqOps#`===`()." => Some(IsEmpty)
      case ("=!=", 0, _) if op.symbol.value == "cats/syntax/EqOps#`=!=`()." => Some(NonEmpty)
      case _ => None
    }

  private def isStrictValue(receiver: Term)(implicit doc: SemanticDocument): Boolean =
    receiver match {
      case _: Term.Name | _: Term.Select =>
        receiver.symbol.info.map(_.signature).collect {
          case ValueSignature(TypeRef(_, symbol, _)) => symbol
          case ValueSignature(ByNameType(TypeRef(_, symbol, _))) => symbol
          case MethodSignature(_, Nil, TypeRef(_, symbol, _)) => symbol
        }.exists(strictReceivers.matches(_))
      case _ => false
    }

  private def standsAlone(tree: Term): Boolean = {
    val (before, rest) = tree.pos.input.text.splitAt(tree.pos.start)
    val after = rest.drop(tree.pos.end - tree.pos.start)
    before.lastOption.forall(c => c.isWhitespace || "([{,;".contains(c)) &&
      (after.startsWith("/*") || after.startsWith("//") || after.headOption.forall(c => c.isWhitespace || ")]},;.".contains(c)))
  }

  @tailrec private def quoted(tree: Tree): Boolean =
    tree match {
      case _: Term.QuotedMacroExpr => true
      case t => t.parent match {
        case Some(parent) => quoted(parent)
        case None => false
      }
    }

  private def rewrite(tree: Term, op: Term.Name, select: Term.Select, check: EmptinessCheck)(implicit doc: SemanticDocument): Patch = {
    val removed = tree.tokens.filter(t => t.end <= select.pos.start || t.start >= select.name.pos.end)
    val dotted = select.tokens.exists(t => t.is[Token.Dot] && t.start >= select.qual.pos.end && t.end <= select.name.pos.start)
    val safe = intComparisons.contains(op.value) &&
      isStrictValue(select.qual) &&
      dotted &&
      standsAlone(tree) &&
      !quoted(tree) &&
      !removed.exists(_.is[Token.Comment])
    if (safe) Patch.replaceTree(select.name, check.method) + Patch.removeTokens(removed) else Patch.empty
  }

  private def comparison(left: Term, op: Term.Name, right: Term, tree: Term)(implicit doc: SemanticDocument): Option[Patch] = {
    def report(select: Term.Select, bound: Int, sizeOnLeft: Boolean): Option[Patch] =
      replacement(op, bound, sizeOnLeft)
        .filter(_ => hasLinearSize(select.qual, select.name.symbol))
        .map(check => Patch.lint(UseEmptinessCheck(tree.pos, check)) + rewrite(tree, op, select, check))

    (left, right) match {
      case (select: Term.Select, Lit.Int(bound)) => report(select, bound, sizeOnLeft = true)
      case (Lit.Int(bound), select: Term.Select) => report(select, bound, sizeOnLeft = false)
      case _ => None
    }
  }

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case t @ Term.ApplyInfix.After_4_6_0(left, op, Type.ArgClause(Nil), Term.ArgClause(List(right), None)) =>
        comparison(left, op, right, t)
      case t @ Term.Apply.After_4_6_0(Term.Select(left, op), Term.ArgClause(List(right), None)) =>
        comparison(left, op, right, t)
    }.flatten.asPatch
}
