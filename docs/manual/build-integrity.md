# Build integrity — Maven artifact checksum verification

jqapi verifies the **byte integrity** of the Maven plugins and dependencies
recorded in its lockfile, using Maven Resolver's native *trusted checksums*
feature (Maven 3.9+); artifacts not recorded are allowed. No third-party plugin
is involved.

## How it works

- `.mvn/maven.config` enables `--strict-checksums` plus the trusted-checksums
  post-processor (SHA-256), with checksum summaries under `.mvn/checksums/`.
  The repository includes `checksums-central.sha256`. The active summary
  filename depends on the Maven Resolver version and repository configuration.
- Because the config lives in `.mvn/maven.config`, **every** `mvn` invocation
  (CI and local) inherits it — the build fails if a resolved artifact's bytes do
  not match the lockfile. Artifacts not present in the lockfile are allowed
  through (`failIfMissing=false`), so the large auxiliary tool trees (SonarCloud,
  OWASP Dependency-Check) do not need to be pinned.

## Regenerating the lockfile (after bumping any dependency or plugin)

Any change to a dependency or plugin version changes artifact bytes, so the
lockfile must be re-recorded and committed:

```bash
mvn -Daether.artifactResolver.postProcessor.trustedChecksums.record=true verify
git status --short -- .mvn/checksums
```

Review the generated or updated checksum summary before staging it. Maven
Resolver can write a repository-specific filename, such as a
`checksums-central-<repository-key>.sha256` file. Check that the recorded
artifacts match the intended dependency update, then commit the reviewed summary.

## Residual risk (accepted)

- **Trust on first use:** the initial record trusts whatever is resolved at that
  moment; regenerate from a clean environment and review the diff.
- **`failIfMissing=false`:** an artifact under a brand-new coordinate not yet in
  the lockfile is not blocked; mitigated by pinned versions in `pom.xml`,
  `maven-enforcer` `requireUpperBoundDeps`, and code review of `pom.xml` changes.

Background: [issue #23](https://github.com/aitan75/jqapi/issues/23).
