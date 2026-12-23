---
name: release
description: Release a version of scalafix-rules by bumping the version, tagging it and uploading it to the Maven repository. Use when asked to prepare, publish or ship a release.
---

# Releasing

Pushing to `main`, tagging and uploading are public and can't be undone, so get the maintainer's approval first.

1. Start from an up-to-date `main` with passing CI.
2. Set `version` in `build.sbt`, run `sbt test`, and commit that one line with the message `vX.Y.Z`. Bump the minor
   version for a new rule, and the patch version for a change to an existing one.
3. Push the commit to `main`, then tag it `vX.Y.Z` and push the tag.
4. Upload it from the tagged commit, with AWS credentials that can write to the bucket:

   ```bash
   sbt publish      # writes the files to a local directory only
   sbt s3Release    # uploads them to the bucket
   ```

   `sbt publish` reports success without uploading anything, so a release isn't out until `s3Release` has run.
5. Check that the release can be downloaded for both Scala versions:

   ```bash
   curl -fsSI https://maven.bondlink-cdn.com/bondlink/scalafix-rules_2.13/X.Y.Z/scalafix-rules_2.13-X.Y.Z.pom
   curl -fsSI https://maven.bondlink-cdn.com/bondlink/scalafix-rules_2.12/X.Y.Z/scalafix-rules_2.12-X.Y.Z.pom
   ```
