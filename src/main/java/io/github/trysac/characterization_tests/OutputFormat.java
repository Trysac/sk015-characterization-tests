package io.github.trysac.characterization_tests;

import java.util.Locale;
import java.util.Objects;

/** Supported report output formats for the CLI. */
public enum OutputFormat {
  /** JSON output format. */
  JSON,
  /** Markdown output format. */
  MD;

  /**
   * Parses a format string (`json` or `md`).
   *
   * @param raw the format string
   * @return the corresponding {@link OutputFormat}
   * @throws ChartestException if the format is unknown
   */
  public static OutputFormat parse(String raw) {
    Objects.requireNonNull(raw, "raw");
    return switch (raw.strip().toLowerCase(Locale.ROOT)) {
      case "json" -> JSON;
      case "md", "markdown" -> MD;
      default -> throw new ChartestException("INVALID_FORMAT", "Unsupported format: " + raw);
    };
  }
}
