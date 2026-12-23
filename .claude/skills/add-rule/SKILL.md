---
name: add-rule
description: Add a Scalafix rule to this repository or change an existing one, including its autofix, fixtures, service registration and README entry. Use when writing a new lint or rewrite, fixing a false positive or a missed match, or adding an autofix to a rule that only reports.
---

# Adding or changing a rule

## Before writing one

Look for the rule in Scalafix's [built-in](https://scalacenter.github.io/scalafix/docs/rules/overview.html) and
[community](https://scalacenter.github.io/scalafix/docs/rules/community-rules.html) rules. To ban one symbol, configure
`Disable` instead of writing a rule (`input/src/main/scala/fix/Disable.scala` has an example). A rule belongs here when any Scala codebase could use it and its suggested fix
needs only public libraries.

## Matching

- Match resolved symbols with `SymbolMatcher.exact` in a `SemanticRule`, not names or text. Use a `SyntacticRule` only
  when the syntax alone decides, as in `NoUnnecessaryCase`.
- A type that decides the match comes from SemanticDB: the signature of a symbol, or the synthetics of a term for an
  inferred type argument. When neither gives the type, skip the code instead of guessing.
- Scala 3 always records inferred type arguments. Scala 2 records them only with `-P:semanticdb:synthetics:on`. Say so
  in the README when a rule needs them.
- A symbol can differ between Scala versions: `List#length` resolves to a different owner on 2.12 and 2.13. List each
  one.
- The signature of `f` describes `f(0)` only when `f` takes that parameter list. For `def f: List[A]`, `f(0)` is an
  `A`.

## Autofixes

Every autofix preserves runtime behavior; the rule is in `CLAUDE.md`. Before adding one, look for an input that breaks
it:

- a lazy collection, an iterator, or a by-name argument that is evaluated a different number of times
- a subclass that overrides one of the two methods
- a result type that widens or narrows, which can change overload or implicit resolution
- named arguments, whose names can differ between the two methods
- parentheses, infix and postfix calls, and comments inside the replaced code

When an input breaks the rewrite, keep the report and leave out the patch for it.

## Checklist

The README's Development section covers registering a rule and how the `input` and `output` fixtures work.

- The diagnostic names the replacement.
- A configurable rule has a public constructor with no arguments, and reads its settings in `withConfiguration`, as
  `LinearSizeCompare` does.
- The fixtures include code the rule must not report and matches it must not rewrite.
- The `output` fixture still uses its imports after the rewrite, because unused imports are errors.
- The README has a section for the rule in alphabetical order, and its table of contents is regenerated with `doctoc`.

Run `sbt test` from the root, which also compiles the `output` fixtures, then follow the `try-on-project` skill: fixtures only cover the cases you thought of.
