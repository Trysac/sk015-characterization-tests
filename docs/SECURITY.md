# Security notes

## Threat model

- **Execution**: The library analyzes source code and golden files statically. It never executes user code, never initializes JVM classes from input, and never deserializes untrusted bytes using `ObjectInputStream`.
- **Network**: No network calls, sockets, or HTTP requests are performed. All operations are local.
- **Filesystem**: Operations are bounded by the provided `src` or `test-dir` paths. Files exceeding 1 MiB or directory trees deeper than 32 levels are rejected.
- **Input validation**: Input flags, file paths, and class names are validated against regex patterns or existence checks; invalid inputs result in `ChartestException` (exit code 2).

## Limits

- Maximum file size for scan/read: 1 MiB.
- Maximum recursion depth: 32.
- Maximum message length in exceptions: 200 characters.