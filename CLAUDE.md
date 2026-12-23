# CLAUDE.md

Guidance for Claude Code when working in this repository.

## What this is

A library of [Scalafix](https://scalacenter.github.io/scalafix/) rules, published as `bondlink::scalafix-rules` to
BondLink's public Maven repository. The rules compile on Scala 2.12 and 2.13, which are the versions Scalafix loads
rules from, and they lint Scala 2.12, 2.13 and 3 code. `README.md` documents the rules for users.

This repository is public. Keep private code, project names and figures measured on a private codebase out of commits,
pull requests, fixtures and docs.

## Every autofix preserves runtime behavior

A rewrite that changes what the program does is a bug, however unlikely the input. The rewritten code must compile and
return the same result, run the same side effects in the same order, evaluate the same elements, and throw in the same
cases.

- Rewrite only when the types prove the two forms are the same. Report the other matches without rewriting them.
- A static type can hide a lazy value. Changing `xs.size > 0` to `xs.nonEmpty` is safe when `xs` is a `List`, because
  neither one evaluates an element. It isn't safe when `xs` is a `Seq`, which can be a `LazyList` at runtime: `size`
  evaluates every element and `nonEmpty` only the first.
- Report without rewriting when the replaced code contains a comment, so the rewrite never deletes one.

## Layout

| Directory | Contents |
|---|---|
| `rules/src/main/scala/fix/` | The rules, one file each. |
| `rules/src/main/resources/META-INF/services/scalafix.v1.Rule` | The list Scalafix loads rules from. A rule missing here can't be found by name. |
| `input/src/main/scala/fix/` | Test code for each rule, with the expected reports in `assert` comments. |
| `output/src/main/scala/fix/` | The same code after the rule's rewrites. |
| `input/src/main/scala-3/`, `output/src/main/scala-3/` | Test code that only compiles on Scala 3. |
| `tests/` | The `scalafix-testkit` suite that compares the two. |

## Commands

```bash
sbt test                 # compiles everything and runs the tests; this is all CI runs, on several Java versions
sbt rules2_13/compile    # compiles the rules for one Scala version
sbt publishLocal         # publishes to the local Ivy repository
```

## Skills

| Task | Skill |
|---|---|
| Adding or changing a rule | `add-rule` |
| Running an unreleased rule on a real codebase | `try-on-project` |
| Releasing a version | `release` |
