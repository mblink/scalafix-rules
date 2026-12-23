# BondLink scalafix rules

<!-- START doctoc generated TOC please keep comment here to allow auto update -->
<!-- DON'T EDIT THIS SECTION, INSTEAD RE-RUN doctoc TO UPDATE -->

- [Rules](#rules)
  - [`DisableConstructor`](#disableconstructor)
  - [`DisableInStaticInit`](#disableinstaticinit)
  - [`GivenUsing` (specific to Scala 3)](#givenusing-specific-to-scala-3)
  - [`LinearSizeCompare`](#linearsizecompare)
  - [`MapGetOrElse`](#mapgetorelse)
  - [`NoUnnecessaryCase` (specific to Scala 3)](#nounnecessarycase-specific-to-scala-3)
  - [`NoUnnecessaryForComprehension`](#nounnecessaryforcomprehension)
  - [`NoUnnecessaryPure` (specific to Scala 3)](#nounnecessarypure-specific-to-scala-3)
  - [`NoWithForExtends` (specific to Scala 3)](#nowithforextends-specific-to-scala-3)
  - [`OptionFoldBoolean`](#optionfoldboolean)
  - [`StrictSubclassAccess`](#strictsubclassaccess)
- [Development](#development)
  - [ServiceLoader configuration](#serviceloader-configuration)
  - [Compiling](#compiling)
  - [Testing](#testing)

<!-- END doctoc generated TOC please keep comment here to allow auto update -->

## Rules

### `DisableConstructor`

This rule allows you to disable certain class constructors using regex patterns. It's similar to the `Disable` rule from
Scaluzzi.

See [the test input](input/src/main/scala/fix/DisableConstructor.scala) for example configuration.

### `DisableInStaticInit`

This rule disables references to certain symbols, matched by regex patterns, where they're evaluated while an `object`
or top-level definition is initialized: the right-hand side of a `val`, `lazy val`, or parameterless `given`, or a
statement in an `object` body. The value is computed once and kept for the life of the JVM, so it's meant for symbols
whose result should change between calls, such as reading the current time.

References inside a `def`, a class or trait body, a lambda, a partial function, an eta-expansion (`now _`), a `given`
with parameters, or a `val` typed as a context function aren't reported, since those are evaluated on each use. The
arguments of an `enum` case (`case Boot extends Phase(now())`) are reported, since each case is built once. A
definition's own name and the qualifier of a selection (`Clock` in `Clock.tick()`) aren't matched, and the message
names the matched symbol.

The check is syntactic. A lambda run during initialization, such as `List(1).map(_ => now())`, isn't reported. A
by-name or context-function argument is reported whether the callee runs it right away, as `opt.getOrElse(now())`
does, or keeps it for later, as `Eval.always(now())` or `withSession(query(now()))` (where `withSession` takes a
`Session ?=> A`) do. Scala 3's automatic eta-expansion (`val f: () => Long = now`) is reported.

`DisableInStaticInit.implicits` takes the same kind of patterns and reports a call in the same positions when one of
the matching symbols is passed to it implicitly, e.g. a `given` clock that every time-dependent method takes as a
`using` parameter. This relies on the implicit arguments that SemanticDB records as synthetics, which Scala 3 always
does and Scala 2 only with `-P:semanticdb:synthetics:on`.

See the test inputs for example configuration: [symbols](input/src/main/scala/fix/DisableInStaticInit.scala) and
implicits for [Scala 3](input/src/main/scala-3/fix/DisableInStaticInitImplicits.scala) and
[Scala 2](input/src/main/scala/fix/DisableInStaticInitImplicits2.scala).

### `GivenUsing` (specific to Scala 3)

This rule enforces that the `given` and `using` keywords are used in place of the `implicit` keyword.

See the [test input file](input/src/main/scala-3/fix/GivenUsing.scala) for examples of what's reported.

### `LinearSizeCompare`

This semantic lint reports comparisons that compute a Scala collection's `size` or `length` to check whether it's
empty. For example, `list.length == 0` can use `list.isEmpty`, and `0 < iterator.size` can use `iterator.nonEmpty`.
It also recognizes the equivalent comparisons with `1`, such as `size < 1` and `size >= 1`, and Cats `===` and `=!=`.
On an iterator, computing the size can consume elements. The suggested checks use `hasNext` and leave elements
available for iteration.

The rule rewrites a comparison made with `==`, `!=`, `<`, `<=`, `>` or `>=` when its receiver is a value, or a `def`
without parameters, whose type is `List` or immutable `Queue`, such as `xs` or `order.items`. The result is the same
unless the collection holds more than `Int.MaxValue` elements, which overflows `size`, or contains a list built with a
`null` tail, which makes `size` throw. It reports these without rewriting them:

- Other collections. Computing the size of a lazy collection evaluates every element, computing the size of an iterator
  consumes it, and a `LinearSeq`, `Seq` or `Iterable` can hold a lazy collection at runtime.
- Other receivers, such as a call with arguments or an implicitly converted value.
- Cats `===` and `=!=`, whose result depends on the `Eq` in scope.
- Code where the rewrite would delete a comment or could join two words or operators.
- Code inside a Scala 3 quote, because a macro can match the structure of an expression.

The rule uses the resolved method and the receiver's static type to identify linear size or length implementations.
It covers collections such as `List`, `LinearSeq`, immutable `Queue`, `LazyList`, `Stream`, `Iterator`, and `View`,
while excluding constant-time cases such as `Vector`, `ArraySeq`, arrays, and hash maps and sets. A generic `Seq`
or `Iterable` may have a linear size, so the rule reports those static types by default. To report only known linear
cases, set `LinearSizeCompare.reportGenericSeq = false`.

The rule reads the receiver's type from the SemanticDB signature of a named value or a called method's declared result
type. It uses static types, so it cannot determine the runtime collection behind a generic type, and it doesn't infer
the types of other expressions, such as an indexed element (`lists(0)`) or a method returning a type parameter. When
a shared method requires a receiver type and the rule cannot recover that type, it skips the comparison.

See the [test input file](input/src/main/scala/fix/LinearSizeCompare.scala) for examples.

### `MapGetOrElse`

This rule enforces the use of `fold` instead of `map...getOrElse`. This applies to any types for which `map...getOrElse`
can be used, e.g. `Option` and `Either`.

See the [test input file](input/src/main/scala/fix/MapGetOrElse.scala) for examples of what's reported.

### `NoUnnecessaryCase` (specific to Scala 3)

This rule enforces that the `case` keyword is not used unnecessarily in functions.
For example, the following code compiles:

```scala
Some((1, 2)).map { case (i, j) => i + j }
```

but the `case` keyword adds runtime overhead and is no longer necessary in Scala 3. This rule will warn that `case` is unnecessary:

```scala
Some((1, 2)).map { case (i + j => i + j }/*
                   ^^^^^^^^^^^^^^^^^^^^
The `case` keyword is unnecessary here */
```

Instead you can write:

```scala
Some((1, 2)).map((i, j) => i + j)
```

See the [test input file](input/src/main/scala-3/fix/NoUnnecessaryCase.scala) for examples of what's reported.

### `NoUnnecessaryForComprehension`

This rule enforces that you don't use for comprehensions when the for comprehension contains a single statement.

See the [test input file](input/src/main/scala/fix/NoUnnecessaryForComprehension.scala) for examples of what's reported.

### `NoUnnecessaryPure` (specific to Scala 3)

This rule enforces that you don't use `x <- foo.pure[...]` on the first line of a for comprehension.
Instead you can just write `x = foo`.

This assumes that you're compiling your Scala 3 code with
[for comprehension improvements](https://docs.scala-lang.org/sips/better-fors.html) enabled.
In Scala 3.6, you can enable this with the `-language:experimental.betterFors` compiler flag.
In Scala 3.7, you can enable it with the `-preview` compiler flag.

See the [test input file](input/src/main/scala-3/fix/NoUnnecessaryPure.scala) for examples of what's reported.

### `NoWithForExtends` (specific to Scala 3)

This rule enforces that you use commas when extending multiple classes/traits instead of the `with` keyword. For example:

```scala
trait Foo
trait Bar

object Baz extends Foo with Bar/*
                       ^^^^
The `with` keyword is unnecessary here, replace with a comma */
```

See the [test input file](input/src/main/scala-3/fix/NoWithForExtends.scala) for examples of what's reported.

### `OptionFoldBoolean`

This rule rewrites `opt.fold` with a `Boolean` literal and a `Boolean` result to the method that says the same thing:

```scala
opt.fold(false)(_ > 0) // opt.exists(_ > 0)
opt.fold(true)(_ > 0)  // opt.forall(_ > 0)
```

A `fold` with a comment next to the literal is reported but not rewritten, so the comment isn't lost. A `fold` with a named
function argument (`opt.fold(false)(f = ...)`) isn't reported.

The result type is read from SemanticDB. In Scala 2, add `-P:semanticdb:synthetics:on` to `scalacOptions`, or only a `fold`
with an explicit type argument (`opt.fold[Boolean](false)(...)`) is reported.

See the [test input file](input/src/main/scala/fix/OptionFoldBoolean.scala) for examples of what's reported.

### `StrictSubclassAccess`

This rule enforces that overridden `def`s and `val`s don't have stronger access privileges than their superclass, i.e.
that the `def`/`val` is not more accessible to outside code than it is in the superclass.

For example, the scala compiler allows the following code to compile:

```scala
trait Super {
  // Protected method in superclass
  protected def test: Unit = ()
}
object Sub extends Super {
  // Public method in subclass
  override def test: Unit = println("Sub.test")
}
```

This rule will identify that `override def test` in `Sub` is not defined with the same `protected` access modifier as
its superclass. The error looks like this:

```scala
object Sub extends Super {
  override def test: Unit = println("Sub.test")/*
  ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
  Subclass access 'public' does not match superclass access 'protected' */
}
```

See `def allowed` in [`rules/.../StrictSubclassAccess.scala`](https://github.com/mblink/scalafix-rules/blob/main/rules/src/main/scala/fix/StrictSubclassAccess.scala#L35-L72)
for the full list of super/subclass access combinations that are allowed by the rule.

## Development

### ServiceLoader configuration

Each rule must be included in the ServiceLoader configuration file in order to be loaded. This
file is located in the `rules/src/main/resources/META-INF/services` directory.

### Compiling

Clone the repository, `cd` into the `scalafix` directory, and start SBT:

```bash
git clone git@github.com:mblink/scalafix-rules.git
cd scalafix-rules
sbt
```

Once SBT is loaded, you can compile everything by simply running `compile`.

### Testing

Tests are implemented and run with `scalafix-testkit`. You can run the tests in SBT against all supported scala versions
with `tests/test`.

Each test must have two files:

```
input/src/main/scala/fix/TestName.scala
output/src/main/scala/fix/TestName.scala
```

The file in the `input` directory should list the scalafix rule to be tested in a comment at the top, and can contain
comments with assertions about expected scalafix linting behavior.

The file in the `output` directory should contain the equivalent code as the `input` file, but with the comments
removed, and with any automated scalafix changes applied.

`scalafix-testkit` will apply the rule to the `input` code and verify two things:

1. That all assertions in the `input` code were true
2. That the `output` code matches the result of applying the rule to the `input` code

For an example of a lint-only rule, imagine one named `ExampleLintRule` that adds a linting error when a `val` is
equal to the literal string `"example"`. The `input` and `output` files for its test might look like this:

```scala
// input/src/main/scala/fix/ExampleLintRule.scala
/*
rule = ExampleLintRule
*/
package fix

object ExampleLintRule {
  val example = "example"/* assert: ExampleLintRule
  ^^^^^^^^^^^^^^^^^^^^^^^
  Don't use the literal string "example" */
}

// output/src/main/scala/fix/ExampleLintRule.scala
package fix

object ExampleLintRule {
  val example = "example"
}
```

For an example of a rewrite rule, imagine one named `ExampleRewriteRule` that changes the literal string `"example"` to
`"foobar"`. The `input` and `output` files for its test might look like this:

```scala
// input/src/main/scala/fix/ExampleRewriteRule.scala
/*
rule = ExampleRewriteRule
*/
package fix

object ExampleRewriteRule {
  val example = "example"
}

// output/src/main/scala/fix/ExampleRewriteRule.scala
package fix

object ExampleRewriteRule {
  val example = "foobar"
}
```
