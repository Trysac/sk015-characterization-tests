# Rules Reference

Every rule emitted by `characterization-tests` has severity `error` and causes the CLI to exit with code `1`.

## SK015-R01

- **What**: Public method in a scanned Java class has no corresponding `.approved.json` golden master file.
- **Why**: Refactoring a public method without an approved characterization baseline leaves callers unprotected against unintended behavioral changes.
- **Fix**: Scaffold a characterization test with `chartest scaffold`, record the baseline output into `src/test/resources/golden/<Class>.<method>.<case>.approved.json`, and commit it before refactoring.
- **Heuristic caveat**: Matches `public` method declarations via lexical line scanning and checks for matching `<Class>.<method>.*.approved.json` files in sibling `src/test/resources/golden/` or `golden/` directories.

## SK015-R02

- **What**: A golden file contains an ISO-8601 timestamp (e.g. `2026-12-02T10:00:00Z`), a UUID (`8-4-4-4-12` hex), or a default `Object.hashCode()` string (`package.Class@hex`).
- **Why**: Nondeterministic values change on every execution, making the golden master fail spuriously.
- **Fix**: Inject a fixed `java.time.Clock`, a seeded `Random` / deterministic UUID supplier, and override `toString()` or configure deterministic JSON serialization.
- **Heuristic caveat**: Any literal UUID or ISO-8601 timestamp intentionally stored as static fixture data will match unless replaced with a scrubbed placeholder or fixed constant date outside the ISO-8601 instant pattern.

## SK015-R03

- **What**: A golden file is 0 bytes or contains only whitespace.
- **Why**: An empty golden master provides zero assertion value and typically indicates an incomplete recording run.
- **Fix**: Re-run the characterization harness in recording mode and verify that the serialized output is written completely.
- **Heuristic caveat**: If a method genuinely returns an empty string, wrap the recorded result in a JSON envelope such as `{"result": ""}`.

## SK015-R04

- **What**: Production source code calls `Instant.now()`, `LocalDateTime.now()`, `LocalDate.now()`, `System.currentTimeMillis()`, `new Date()`, `new Random()`, `Math.random()`, or `UUID.randomUUID()` directly.
- **Why**: Direct clock and random calls prevent reproducible characterization tests.
- **Fix**: Extract a seam by passing a `Clock`, `RandomGenerator`, or identifier `Supplier` into the constructor or method overload.
- **Heuristic caveat**: Static analysis flags direct constructor and static invocations even if the method is dead code.

## SK015-R05

- **What**: Production source code directly invokes `DriverManager.getConnection(...)`, `HttpClient.newHttpClient()`, `Files.readString(...)`, `new FileInputStream(...)`, `new Socket(...)`, or similar external I/O APIs.
- **Why**: Characterization tests must run deterministically in memory without live databases, network sockets, or local filesystem dependencies.
- **Fix**: Extract a repository interface or functional seam and supply an in-memory fake in the characterization test.
- **Heuristic caveat**: Intended thin I/O adapter classes will also trigger this rule; focus characterization tests on the domain logic calling the adapter.

## SK015-R06

- **What**: An unapproved `.received` (or `.received.json` / `.received.txt`) file is present in the test directory.
- **Why**: Leftover `.received` files mean a test run produced output that differed from the approved golden master and was never resolved.
- **Fix**: Compare `.received` with `.approved`, fix the regression or approve the baseline prior to refactoring, and remove the `.received` file.
- **Heuristic caveat**: Matches any file whose name ends with `.received` or contains `.received.`.

## SK015-R07

- **What**: A golden master file and a production `.java` file under `src/main/` are both listed in the `--changed` file list.
- **Why**: Modifying the golden master in the same commit as a production refactoring hides behavioral regressions.
- **Fix**: Commit golden master baselines in a dedicated commit before refactoring, or separate intentional behavior changes from pure refactorings.
- **Heuristic caveat**: Relies on the caller passing an accurate list of changed file paths via `--changed`.
