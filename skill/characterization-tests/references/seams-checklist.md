# Legacy Java Seams Checklist (Lite)

Use this checklist before recording golden master files so that captured outputs remain deterministic across runs.

## 1. Time and Clock Seams (`SK015-R02`, `SK015-R04`)

- [ ] Replace `Instant.now()`, `LocalDateTime.now()`, and `LocalDate.now()` with `Instant.now(clock)` using an injected `java.time.Clock`.
- [ ] Replace `new Date()` and `System.currentTimeMillis()` with `clock.millis()`.
- [ ] In characterization tests, pass `Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC)`.

## 2. Randomness and Identifier Seams (`SK015-R02`, `SK015-R04`)

- [ ] Replace `UUID.randomUUID()` with a `Supplier<UUID>` seam or deterministic sequence in tests.
- [ ] Replace `new Random()` and `Math.random()` with an injected `Random` seeded with a constant (for example `new Random(42L)`).

## 3. Object Serialization Stability (`SK015-R02`)

- [ ] Ensure value objects override `toString()` or serialize via deterministic JSON fields instead of Java's default `ClassName@hexHashCode` (`com.acme.Order@4f023edb`).
- [ ] Sort map keys and set elements before writing `.approved.json` files.

## 4. Golden File Hygiene (`SK015-R03`, `SK015-R06`)

- [ ] Verify every `.approved.json` file is non-empty and contains valid structured output.
- [ ] Delete or approve every `.received` / `.received.json` file before committing.
