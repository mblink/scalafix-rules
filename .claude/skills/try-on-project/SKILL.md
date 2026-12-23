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

Work in a separate worktree of the project, not in someone's working tree. Point its
`scalafixDependencies` at the snapshot, add the rule to `.scalafix.conf`, and run `scalafixAll --check` to list the
reports and rewrites without changing files. Then run `scalafixAll` to apply them.

## 3. Check the result

- Read every report. Each one must be code the rule means to catch.
- When there are no reports, add a violation temporarily, to prove the rule ran and could see the code.
- Search the project's text for the pattern and account for each match the rule didn't report.
- Read every rewritten line and check that it behaves the same as the original.
- Compile the project, including its tests, and run its tests.

Turn each wrong or missed case into a fixture before fixing the rule. Write the fixture from scratch: this repository
is public, and the project may not be.
