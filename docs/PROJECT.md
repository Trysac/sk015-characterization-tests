# Project record

## Objective

Create characterization (golden master) tests for legacy Java code before refactoring: find seams, record current behavior, detect nondeterminism and verify it is unchanged. Use before refactoring untested code.

## Scope

- In-scope: CLI and library API for scanning (`scan`), scaffolding (`scaffold`), and verifying (`verify`) characterization tests; enforcement of SK015-R01 to SK015-R07.
- Out-of-scope: Automatically refactoring code, generating inputs via fuzzing, and supporting languages other than Java (e.g., C#).

## Effort metrics

| Metric | Value |
|---|---|
| Tokens (input / output) | 3072372 / 38466 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.2884 |

## Factory run sk015 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | google/gemini-4-argon | yes | 8623 | 29541 | 0 | 0 | 0.6253 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 192080 | 2694 | 0 | 795863 | 0.2139 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 239374 | 1250 | 0 | 951761 | 0.2556 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 55777 | 1864 | 0 | 201924 | 0.0640 |
| 2026-12-03 | audit | google/gemini-3.8-flash | no | 100286 | 710 | 0 | 477061 | 0.1137 |
| 2026-12-03 | docs | google/gemini-3.1-flash-lite | no | 25384 | 1506 | 0 | 0 | 0.0086 |
| 2026-12-03 | docs | google/gemini-3.1-flash-lite | no | 24239 | 901 | 0 | 0 | 0.0074 |

Total: $1.2884. Prices: vertex line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
