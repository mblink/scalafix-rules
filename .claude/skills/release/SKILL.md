---
name: release
description: Release a version of scalafix-rules by bumping the version, tagging it and uploading it to the Maven repository. Use when asked to prepare, publish or ship a release.
---

# Releasing

Pushing to `main`, tagging and uploading are public and can't be undone, so get the maintainer's approval first.

1. Start from an up-to-date `main` with passing CI.
2. Set `version` in `build.sbt`, run `sbt test`, and commit that one line with the message `vX.Y.Z`. The
   maintainer chooses the version.
3. Push the commit to `main`, then tag it `vX.Y.Z` and push the tag.
4. Upload it from the tagged commit, with AWS credentials that can write to the bucket:

   ```bash
   sbt publish      # writes the files to a local directory only
   sbt s3Release    # uploads them to the bucket
   ```

   `sbt publish` reports success without uploading anything, so a release isn't out until `s3Release` has run.
5. Download the POM and the jar for both Scala versions, and check that each jar lists the released rules:

   ```bash
   V=X.Y.Z; D=$(mktemp -d)
   for s in 2.12 2.13; do
     u=https://maven.bondlink-cdn.com/bondlink/scalafix-rules_$s/$V/scalafix-rules_$s-$V
     curl -fsS -o "$D/$s.pom" "$u.pom" && curl -fsS -o "$D/$s.jar" "$u.jar" &&
       unzip -p "$D/$s.jar" META-INF/services/scalafix.v1.Rule
   done
   ```
