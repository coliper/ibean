# Releasing Coliper IBean

Releases are published to [Maven Central](https://central.sonatype.com/artifact/org.coliper/ibean)
through the Sonatype **Central Portal**, using the Gradle plugin
[com.vanniktech.maven.publish](https://vanniktech.github.io/gradle-maven-publish-plugin/central/).
The old OSSRH upload (`oss.sonatype.org`) does not exist anymore.

A release can be uploaded either by GitHub Actions (push a version tag) or locally. In both cases
the upload creates a *deployment* on the Central Portal that has to be published manually there.


## One-Time Setup

### Central Portal account and user token

1. Log in at <https://central.sonatype.com> and check that the namespace `org.coliper` is listed
   and verified under *Namespaces*.
2. Generate a **user token** (*View Account* > *Generate User Token*). The token consists of a
   name and a password; these, not your login, are the credentials for uploads.

### GPG signing key

Maven Central requires all artifacts to be signed with a GPG key whose public key is published on
a key server. An existing key can be reused. To create a new one:

```sh
gpg --full-generate-key
gpg --keyserver keys.openpgp.org --send-keys <key id>
```

### Credentials for local uploads

Put the following into `~/.gradle/gradle.properties` (never into the project, the project's
`gradle.properties` is ignored by git for that reason):

```properties
mavenCentralUsername=<user token name>
mavenCentralPassword=<user token password>

signing.keyId=<last 8 characters of the key id>
signing.password=<key passphrase>
signing.secretKeyRingFile=<path to exported key ring, e.g. C:/Users/me/.gnupg/secring.gpg>
```

Export the key ring file with `gpg --export-secret-keys -o secring.gpg <key id>`.

Alternatively provide the key in memory as environment variables (this is what GitHub Actions
does): `ORG_GRADLE_PROJECT_signingInMemoryKey` (output of
`gpg --export-secret-keys --armor <key id>`), `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`,
`ORG_GRADLE_PROJECT_mavenCentralUsername` and `ORG_GRADLE_PROJECT_mavenCentralPassword`.

### Secrets for GitHub Actions

Add these repository secrets under *Settings* > *Secrets and variables* > *Actions*:

| Secret | Value |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | user token name |
| `MAVEN_CENTRAL_PASSWORD` | user token password |
| `SIGNING_KEY` | output of `gpg --export-secret-keys --armor <key id>`, complete including the `BEGIN`/`END` lines |
| `SIGNING_KEY_PASSWORD` | passphrase of the key |


## Release Steps

1. Set the release version in `build.gradle` (`version = '0.9.0'`, no `-SNAPSHOT`).
2. Build and test: `./gradlew clean build`
3. Update the documentation:
   * `./gradlew createFullDoc` updates `docs/index.md` and `docs/userguide.md`, replaces the
     Javadoc in `docs/api` and replaces `README.md` in the project root with the generated
     `build/README.md`.
   * `./gradlew createUserManuals` only creates the manuals: `docs/index.md`,
     `docs/userguide.md` and `build/README.md`, which is not copied to the project root.
4. Commit, then tag and push the tag:

   ```sh
   git tag v0.9.0
   git push origin v0.9.0
   ```

   The workflow [release.yml](.github/workflows/release.yml) checks that the tag matches the
   version in `build.gradle`, builds and tests the project and uploads it.

   To upload locally instead of by GitHub Actions run `./gradlew publishToMavenCentral`.
5. Open [Deployments on the Central Portal](https://central.sonatype.com/publishing/deployments),
   wait until the deployment is *validated* and click **Publish**. After 10 to 30 minutes the
   release is available on Maven Central.

A published release cannot be changed or deleted. If validation fails, drop the deployment on the
Central Portal, fix the problem and upload again.

To publish without the manual step in the Central Portal, use
`./gradlew publishAndReleaseToMavenCentral` instead of `publishToMavenCentral` (locally or in the
workflow).


## Testing the Publication Locally

`./gradlew publishToMavenLocal` installs the artifacts (jar, sources, javadoc, POM and Gradle
module metadata) into the local Maven repository `~/.m2`. No credentials and no signing key are
needed for that; if a signing key is configured the artifacts are signed as well.
