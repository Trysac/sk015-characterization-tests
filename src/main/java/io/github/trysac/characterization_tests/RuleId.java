package io.github.trysac.characterization_tests;

/** Enumeration of characterization test analysis rules. */
public enum RuleId {
  /** Public method without a golden file. */
  SK015_R01("SK015-R01", "error", "Public method without a golden master file"),
  /** Golden file containing timestamp, UUID, or default Object.hashCode(). */
  SK015_R02(
      "SK015-R02",
      "error",
      "Golden file contains nondeterministic value (timestamp, UUID, or default hashCode)"),
  /** Empty golden file. */
  SK015_R03("SK015-R03", "error", "Golden file is empty (0 bytes or blank)"),
  /** Direct clock or randomness usage without a seam. */
  SK015_R04(
      "SK015-R04",
      "error",
      "Direct clock or random usage (Instant.now, new Date, Random) without seam"),
  /** Direct network, database, or file I/O without a fake or seam. */
  SK015_R05(
      "SK015-R05", "error", "Direct network, database, or file system access without a fake seam"),
  /** Unapproved .received file present. */
  SK015_R06("SK015-R06", "error", "Unapproved .received file present in test directory"),
  /** Golden file modified in the same changeset as production code. */
  SK015_R07(
      "SK015-R07", "error", "Golden file modified in the same changeset as production source code");

  private final String id;
  private final String severity;
  private final String summary;

  RuleId(String id, String severity, String summary) {
    this.id = id;
    this.severity = severity;
    this.summary = summary;
  }

  /**
   * Returns the canonical rule identifier string (for example {@code "SK015-R01"}).
   *
   * @return the rule identifier
   */
  public String id() {
    return id;
  }

  /**
   * Returns the severity of the rule.
   *
   * @return the severity string
   */
  public String severity() {
    return severity;
  }

  /**
   * Returns the default summary description of the rule.
   *
   * @return the summary
   */
  public String summary() {
    return summary;
  }
}
