# CLI Usage (`chartest`)

`characterization-tests` (`io.github.trysac.characterization_tests.ChartestCli`) is a deterministic, offline analyzer and test-harness generator for legacy Java code. It never executes user code, makes network calls, or reads environment variables.

## Commands

### 1. `scan`

Scans a Java source file or directory for public methods lacking `.approved.json` golden files (`SK015-R01`), direct clock/random usage without seams (`SK015-R04`), and direct external I/O without fakes (`SK015-R05`).

```sh
chartest scan <src> [--format json|md]
```

- `<src>`: Path to a Java source directory (for example `src/main/java`) or a `.java` file.
- `--format json|md`: Output format (defaults to `md`).

### 2. `scaffold`

Generates a compilable JUnit 5 characterization test harness and creates the `golden/` directory.

```sh
chartest scaffold --class <fqcn> --inputs <inputs.json> --out <dir> [--format json|md]
```

- `--class <fqcn>`: Fully qualified class name of the legacy target (e.g. `sample.legacy.OrderPricing`).
- `--inputs <inputs.json>`: JSON file specifying `"method"` and `"cases"`.
- `--out <dir>`: Output directory where the JUnit 5 test class is written.
- `--format json|md`: Summary output format (defaults to `json`).

### 3. `verify`

Inspects a test or golden directory for nondeterministic tokens (`SK015-R02`), empty golden files (`SK015-R03`), unapproved `.received` files (`SK015-R06`), and simultaneous golden + production code modifications (`SK015-R07`).

```sh
chartest verify <test-dir> [--changed <files.txt>] [--format json|md]
```

- `<test-dir>`: Directory containing `.approved.json` / `.received` files.
- `--changed <files.txt>`: Optional file containing newline-separated relative file paths modified in the current changeset.
- `--format json|md`: Output format (defaults to `md`).

## Exit Codes

- `0`: Zero findings (or successful `scaffold`).
- `1`: One or more findings (`SK015-R01` through `SK015-R07`, all severity `error`).
- `2`: Invalid CLI syntax, unknown flag, missing argument, or non-existent input path.
