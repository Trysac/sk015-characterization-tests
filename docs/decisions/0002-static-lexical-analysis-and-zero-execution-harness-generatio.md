# Static Lexical Analysis and Zero-Execution Harness Generation for Characterization Tests

Status: accepted (generated, pending human review)

## Context

Legacy Java codebases often contain side effects, nondeterministic clocks, and external I/O. Running or reflectively loading untrusted user classes inside the CLI would risk side effects, network calls, or non-termination.

## Decision

Implement `scan`, `scaffold`, and `verify` using pure Java 21 standard-library static analysis and template generation without executing or classloading the analyzed code, and pair it with POSIX shell/awk scripts for the Lite and Pro skills.

## Consequences

The CLI and skill scripts run deterministically offline with zero external runtime dependencies, enforcing size and path traversal bounds while generating standard JUnit 5 test source files.
