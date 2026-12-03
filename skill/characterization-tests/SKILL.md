---
name: characterization-tests
description: "Create characterization (golden master) tests for legacy Java code before refactoring: find seams, record current behavior, detect nondeterminism and verify it is unchanged. Use before refactoring untested code."
---

# Characterization Tests (Lite)

Create a reproducible golden master safety net before touching legacy Java classes that lack unit tests.

## When to activate

- "I am going to refactor this legacy class."
- "Add tests before changing behavior."
- "Golden master" or "approval tests".
- "I don't know what this method does."

## Agent workflow

1. Identify the target legacy class and inspect its dependencies for hidden nondeterminism (clocks, random generators, direct file/network/database calls) using `references/seams-checklist.md`.
2. Introduce minimal constructor or parameter seams (`Clock`, `RandomGenerator`, functional interfaces) without changing observable production behavior.
3. Record baseline outputs into `.approved.json` golden files under `src/test/resources/golden/`.
4. Run `sh skill/characterization-tests/scripts/verify.sh src/test/resources/golden` to verify that recorded goldens contain no timestamps, UUIDs, default `Object.hashCode()` values (`SK015-R02`), empty files (`SK015-R03`), or unapproved `.received` artifacts (`SK015-R06`).
5. Refactor in small steps while keeping the characterization tests green.

## Running the verification script

```sh
sh skill/characterization-tests/scripts/verify.sh src/test/resources/golden
```

### Output format and exit codes

- Prints findings as `file:line: RULE message`.
- `0`: No findings.
- `1`: One or more findings detected.
- `2`: Usage error (missing or invalid directory argument).
