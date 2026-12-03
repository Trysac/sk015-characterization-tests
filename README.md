# characterization-tests

Create characterization (golden master) tests for legacy Java code before refactoring: find seams, record current behavior, detect nondeterminism and verify it is unchanged. Use before refactoring untested code.

## Install

Build and verify the library and CLI with Maven (Java 21+):

```sh
mvn test-compile
```

## Usage

Scan Java source code for uncharacterized methods, scaffold a test harness, or verify golden files:

```sh
java -cp target/classes io.github.trysac.characterization_tests.ChartestCli \
  verify src/test/resources/golden --format json
```

## Why not traditional unit testing?

While traditional unit testing is preferred for greenfield code, legacy code often lacks clear boundaries. This utility focuses on golden master characterization to lock in existing behavior safely, differing from incremental affected-test selection tools like `u085`.

## Public API

- `SourceScanner`: Performs bounded, single-pass lexical analysis.
- `GoldenVerifier`: Inspects golden files for nondeterminism (rules SK015-R02, R03, R06, R07).
- `ScaffoldGenerator`: Generates JUnit 5 test classes.
- `ReportFormatter`: Outputs deterministic JSON or Markdown.

### Limits

- File size: 1 MiB max per scanned file.
- Directory depth: 32 max.

## Exit codes

| Code | Meaning |
| --- | --- |
| `0` | Success or no findings. |
| `1` | Error findings detected. |
| `2` | Usage error or unreadable input. |

See [docs/SECURITY.md](docs/SECURITY.md) for security considerations.