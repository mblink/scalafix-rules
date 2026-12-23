package fix

import scala.annotation.tailrec
import scala.meta._
import scalafix.v1._

object OptionFoldBoolean {
  private val optionFold = SymbolMatcher.exact("scala/Option#fold().")
  private val boolean = SymbolMatcher.exact("scala/Boolean#")

  private case class Lint(position: Position, method: String, default: Boolean) extends Diagnostic {
    override def message: String = s"Use `$method` instead of `fold($default)`"
  }
}

class OptionFoldBoolean extends SemanticRule("OptionFoldBoolean") {
  import OptionFoldBoolean._

  @tailrec private def typeArguments(tree: SemanticTree): List[SemanticType] =
    tree match {
      case ApplyTree(fun, _) => typeArguments(fun)
      case TypeApplyTree(_, args) => args
      case _ => Nil
    }

  private def returnsBoolean(fun: Term)(implicit doc: SemanticDocument): Boolean =
    fun match {
      case Term.ApplyType.After_4_6_0(_, Type.ArgClause(List(tpe))) => boolean.matches(tpe.symbol)
      case _ =>
        fun.synthetics.flatMap(typeArguments(_)) match {
          case List(TypeRef(_, symbol, _)) => boolean.matches(symbol)
          case _ => false
        }
    }

  private def foldName(fun: Term): Option[Term.Name] =
    fun match {
      case Term.Select(_, name) => Some(name)
      case Term.ApplyType.After_4_6_0(Term.Select(_, name), _) => Some(name)
      case _ => None
    }

  private def isNamed(arg: Term): Boolean =
    arg match {
      case Term.Assign(_, _) => true
      case _ => false
    }

  override def fix(implicit doc: SemanticDocument): Patch =
    doc.tree.collect {
      case Term.Apply.After_4_6_0(
            folded @ Term.Apply.After_4_6_0(fun, Term.ArgClause(List(Lit.Boolean(default)), _)),
            Term.ArgClause(List(predicate), _)
          ) if returnsBoolean(fun) && !isNamed(predicate) =>
        foldName(fun).filter(optionFold.matches(_)).map { name =>
          val method = if (default) "forall" else "exists"
          val removed = folded.tokens.filter(_.start >= name.pos.end)
          val rewrite =
            if (removed.exists(_.is[Token.Comment])) Patch.empty
            else Patch.replaceTree(name, method) + Patch.removeTokens(removed)
          Patch.lint(Lint(name.pos, method, default)) + rewrite
        }
    }.flatten.asPatch
}
