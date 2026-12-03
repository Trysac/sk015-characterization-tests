package io.github.trysac.characterization_tests;

import java.util.Comparator;
import java.util.Objects;

/**
 * Represents a single deterministic finding produced by {@code scan} or {@code verify}.
 *
 * @param ruleId the rule identifier
 * @param severity the severity level (e.g. {@code "error"})
 * @param file the normalized POSIX relative or target path
 * @param line the 1-based line number
 * @param message the human-readable finding details
 */
public record Finding(RuleId ruleId, String severity, String file, int line, String message)
    implements Comparable<Finding> {

  private static final Comparator<Finding> COMPARATOR =
      Comparator.comparing(Finding::file)
          .thenComparingInt(Finding::line)
          .thenComparing(f -> f.ruleId().id())
          .thenComparing(Finding::message);

  /**
   * Creates a validated finding.
   *
   * @param ruleId the rule identifier
   * @param severity the severity level
   * @param file the normalized file path
   * @param line the 1-based line number (clamped to at least 1)
   * @param message the finding description
   */
  public Finding {
    Objects.requireNonNull(ruleId, "ruleId");
    Objects.requireNonNull(severity, "severity");
    Objects.requireNonNull(file, "file");
    Objects.requireNonNull(message, "message");
    if (line < 1) {
      line = 1;
    }
  }

  /**
   * Convenience factory using the rule's default severity.
   *
   * @param ruleId the rule identifier
   * @param file the normalized file path
   * @param line the 1-based line number
   * @param message the finding message
   * @return a new {@link Finding}
   */
  public static Finding of(RuleId ruleId, String file, int line, String message) {
    return new Finding(ruleId, ruleId.severity(), file, line, message);
  }

  @Override
  public int compareTo(Finding other) {
    return COMPARATOR.compare(this, other);
  }
}
