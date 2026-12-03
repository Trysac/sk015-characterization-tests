package io.github.trysac.characterization_tests;

import java.util.List;
import java.util.Objects;

/** Formats lists of findings deterministically as JSON or Markdown. */
public final class ReportFormatter {

  private ReportFormatter() {}

  /**
   * Formats the given findings in the requested format.
   *
   * @param findings the findings to format
   * @param format the output format
   * @return formatted report text ending with a newline
   */
  public static String format(List<Finding> findings, OutputFormat format) {
    Objects.requireNonNull(findings, "findings");
    Objects.requireNonNull(format, "format");
    List<Finding> sorted = findings.stream().sorted().toList();
    return switch (format) {
      case JSON -> formatJson(sorted);
      case MD -> formatMarkdown(sorted);
    };
  }

  private static String formatJson(List<Finding> sorted) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  \"total\": ").append(sorted.size()).append(",\n");
    sb.append("  \"findings\": [");
    if (!sorted.isEmpty()) {
      sb.append("\n");
      for (int i = 0; i < sorted.size(); i++) {
        Finding f = sorted.get(i);
        sb.append("    {\n");
        sb.append("      \"rule\": \"").append(escapeJson(f.ruleId().id())).append("\",\n");
        sb.append("      \"severity\": \"").append(escapeJson(f.severity())).append("\",\n");
        sb.append("      \"file\": \"").append(escapeJson(f.file())).append("\",\n");
        sb.append("      \"line\": ").append(f.line()).append(",\n");
        sb.append("      \"message\": \"").append(escapeJson(f.message())).append("\"\n");
        sb.append("    }");
        if (i < sorted.size() - 1) {
          sb.append(",");
        }
        sb.append("\n");
      }
      sb.append("  ");
    }
    sb.append("]\n}\n");
    return sb.toString();
  }

  private static String formatMarkdown(List<Finding> sorted) {
    StringBuilder sb = new StringBuilder();
    sb.append("# Characterization Tests Report\n\n");
    sb.append("Total findings: ").append(sorted.size()).append("\n\n");
    if (sorted.isEmpty()) {
      sb.append("No findings detected.\n");
      return sb.toString();
    }
    sb.append("| Rule | Severity | File | Line | Message |\n");
    sb.append("| --- | --- | --- | --- | --- |\n");
    for (Finding f : sorted) {
      sb.append("| ")
          .append(f.ruleId().id())
          .append(" | ")
          .append(f.severity())
          .append(" | ")
          .append(escapeMd(f.file()))
          .append(" | ")
          .append(f.line())
          .append(" | ")
          .append(escapeMd(f.message()))
          .append(" |\n");
    }
    return sb.toString();
  }

  static String escapeJson(String s) {
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '"' -> sb.append("\\\"");
        case '\\' -> sb.append("\\\\");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        default -> sb.append(c);
      }
    }
    return sb.toString();
  }

  private static String escapeMd(String s) {
    return s.replace("|", "\\|").replace("\n", " ").replace("\r", "");
  }
}
