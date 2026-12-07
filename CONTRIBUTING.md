# Contributing to Quarkus Clock

Thanks for your interest in contributing. This guide covers what is specific to this repository.
For everything else, follow the [Quarkiverse wiki](https://github.com/quarkiverse/quarkiverse/wiki)
and the [Quarkus contributing guide](https://github.com/quarkusio/quarkus/blob/main/CONTRIBUTING.md).

By taking part in this project you agree to the [Code of Conduct](CODE_OF_CONDUCT.md).
To report a security issue, see [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Prerequisites

- JDK 21 or later
- Maven 3.8.6 or later

Both minimums are enforced by `io.quarkiverse:quarkiverse-parent`.

## Workflow

1. Fork the repository and create a branch from `main`.
2. Make your change, with tests and docs (see below).
3. Open a pull request against `main`. Direct pushes to `main` are blocked.

For larger changes, open an [issue](https://github.com/quarkiverse/quarkus-clock/issues) first so we can agree on the approach.

## Build

```bash
mvn clean install
```

Build the docs only (generates the configuration reference and renders the Antora pages):

```bash
mvn -pl docs package
```

The rendered pages are in `docs/target/generated-docs/`.

## Code style

This project uses the Quarkus code style through `quarkiverse-parent`: the Eclipse formatter and import order from
`io.quarkus:quarkus-ide-config`.

- A normal build (`mvn clean install`) formats Java sources and sorts imports in the `process-sources` phase.
  To format without building, run `mvn process-sources`.
- CI builds with `-Dno-format`, which **validates** formatting instead of rewriting files.
  An unformatted file fails the build.

Run `mvn process-sources` and commit the result before you open a pull request.
To check locally the same way CI does:

```bash
mvn -B clean install -Dno-format
```

### IDE setup

The formatter files are not stored in this repository. After the first build, they are in your local Maven repository
inside `io/quarkus/quarkus-ide-config/<version>/quarkus-ide-config-<version>.jar` (`eclipse-format.xml` and
`eclipse.importorder`). Configure your IDE with them as described in
[Quarkus — IDE config and code style](https://github.com/quarkusio/quarkus/blob/main/CONTRIBUTING.md#ide-config-and-code-style).

### Coding guidelines

- No `@author` tags. Git history records authorship.
- Keep build-time logic in `deployment` and runtime beans in `runtime`. Add configuration through `@ConfigMapping`.
- Keep the runtime module lean: prefer plain code over heavy use of lambdas and streams where footprint matters.

## Tests

- Extension tests (`QuarkusUnitTest`, Dev UI, dev mode) go in `deployment/src/test`.
- End-to-end tests against a real application go in `integration-tests/`. Classes named `*IT` also run in native mode.
  Without a local GraalVM, build the native image in a container (needs Docker or Podman):

  ```bash
  mvn install -Dnative -Dquarkus.native.container-build
  ```

Run the full build before opening a pull request. Add or update tests for every behavior change.

## Documentation

User documentation lives in `docs/` (Antora) and is published at <https://docs.quarkiverse.io/quarkus-clock/dev/>.

- Update the pages in `docs/modules/ROOT/pages/` when you change behavior, configuration, or public API.
- Configuration reference files under `docs/modules/ROOT/pages/includes/` are generated from the `@ConfigMapping`
  Javadoc. Run `mvn -pl docs package` and commit the regenerated files.
- Code samples live in `docs/modules/ROOT/examples/` and are compiled by the docs build.

## Commits

- Keep commits atomic, with a short imperative subject line and a body that explains why.
- Squash fixup commits before merge if a reviewer asks.

## License

Contributions are accepted under the [Apache License 2.0](LICENSE). By submitting a pull request, you agree that
your contribution is licensed under it. You may add a `Signed-off-by:` line
([Developer Certificate of Origin](https://developercertificate.org/)) with `git commit -s`.
