---
name: try-on-project
description: Run an unreleased version of these rules on a real Scala project and check what they report and rewrite. Use after adding or changing a rule, before releasing, or when investigating a false positive someone reported.
---

# Trying a rule on a real project

## 1. Publish a snapshot locally

```bash
sbt -batch 'set ThisBuild / version := "0.0.0-my-rule-SNAPSHOT"' publishLocal
```

Use a new version for each build you try. sbt and Coursier can keep using the old jar for a version they have already
resolved.

## 2. Run it in the project

Work in a separate worktree of the project, not in someone's working tree.

1. Change the version of the existing `scalafix-rules` entry in `ThisBuild / scalafixDependencies` to the snapshot. If
   the project has no entry, add `"bondlink" %% "scalafix-rules" % "<snapshot>"`.
2. A semantic rule needs `semanticdbEnabled := true`. On Scala 2, a rule that reads inferred type arguments also needs
   `-P:semanticdb:synthetics:on` in `scalacOptions`. Without it, the rule silently misses those cases.
3. Run only the new rule, over main and test code: `sbt 'scalafixAll MyRule --check'`. It lists the reports and
   rewrites without changing files, and exits with an error when it finds any.
4. Add a violation temporarily, in a module and configuration the run covers, to prove the rule ran and could see the
   code. Remove it before you assess the results.
5. Run `sbt 'scalafixAll MyRule'` separately to apply the rewrites.

## 3. Check the result

- Read every report. Each one must be code the rule means to catch.
- Search the project's text for the pattern and account for each match the rule didn't report.
- Read every rewritten line and check that it behaves the same as the original.
- Compile the project, including its tests, and run its tests.

Turn each wrong or missed case into a fixture before fixing the rule. Write the fixture from scratch: this repository
is public, and the project may not be.
