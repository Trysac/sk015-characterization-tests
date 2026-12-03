# Architecture

`characterization-tests` is a library and CLI tool structured for deterministic analysis:

- `ChartestCli`: Entry point managing commands (`scan`, `scaffold`, `verify`) and output formats (JSON/MD).
- `SourceScanner`: Lexical analyzer for rules SK015-R01, R04, and R05 using pattern matching.
- `GoldenVerifier`: Validates golden masters for rules SK015-R02, R03, R06, and R07, enforcing boundary constraints.
- `ScaffoldGenerator`: Generates JUnit 5 code using standard Java String construction.
- `ReportFormatter`: Transforms `Finding` records into sorted, escaped JSON or Markdown.