# Releasing

The source repository is `https://github.com/neephi/redis.fencing` (SSH: `git@github.com:neephi/redis.fencing.git`), and the published Maven group is `io.github.neephi`.

Releases are created by pushing a version tag in the form `vX.Y.Z`. Before tagging, update `version` in the root `build.gradle.kts` to the same version; the workflow rejects a tag that does not match it.

Configure these repository Actions secrets before pushing a release tag:

- `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD`: the username and password generated as a Central Publisher Portal user token, not the Portal login credentials.
- `SIGNING_KEY`: the ASCII-armored private OpenPGP key used to sign the publications.
- `SIGNING_PASSWORD`: the private key passphrase.

The workflow reads the signing key ID from the primary key in the armored key. If you export a signing subkey instead, Gradle also requires its key ID.

Publish the corresponding public signing key to a public keyserver so consumers can verify signatures. The workflow runs the Gradle test suite, checks that the tag matches the project version, publishes locally to validate POM metadata and signed artifacts, then uploads a user-managed deployment to the Central Publisher Portal. It does not publish automatically.

After the workflow succeeds, review the deployment and its validation results in the Central Publisher Portal, then manually publish it there. Allow time for Maven Central synchronization before checking consumer resolution. Published versions are immutable; release corrections with a new version.