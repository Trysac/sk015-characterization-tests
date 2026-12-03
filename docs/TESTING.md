# Testing

## Unit and E2E Tests

- `ChartestCliTest.java`: Covers rule fixtures (positive and negative cases for SK015-R01 through R07), CLI exit codes, scaffold generation validity, and byte-for-byte determinism.
- `TextTest.java`: Verifies normalization and error handling for blank/null inputs.
- `TextPropertiesTest.java`: Property-based tests verifying idempotence of text normalization and deterministic report sorting.

## Coverage

Tests exercise the public API. Line coverage is enforced at 80%.