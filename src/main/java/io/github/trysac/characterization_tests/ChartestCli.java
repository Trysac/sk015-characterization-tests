package io.github.trysac.characterization_tests;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Command-line interface for {@code characterization-tests} ({@code chartest}).
 *
 * <p>Commands:
 *
 * <ul>
 *   <li>{@code scan <src> [--format json|md]}
 *   <li>{@code scaffold --class <fqcn> --inputs <inputs.json> --out <dir> [--format json|md]}
 *   <li>{@code verify <test-dir> [--changed <files.txt>] [--format json|md]}
 * </ul>
 *
 * <p>Exit codes: {@code 0} when no findings exist, {@code 1} when error findings exist, {@code 2}
 * on invalid CLI usage or unreadable input.
 */
public final class ChartestCli {

  private ChartestCli() {}

  /**
   * Entry point for the CLI.
   *
   * @param args command line arguments
   */
  public static void main(String[] args) {
    PrintWriter out = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
    PrintWriter err = new PrintWriter(System.err, true, StandardCharsets.UTF_8);
    int code = run(args, out, err);
    System.exit(code);
  }

  /**
   * Executes the CLI without terminating the JVM.
   *
   * @param args command line arguments
   * @param out standard output writer
   * @param err standard error writer
   * @return exit code ({@code 0}, {@code 1}, or {@code 2})
   */
  public static int run(String[] args, PrintWriter out, PrintWriter err) {
    Objects.requireNonNull(args, "args");
    Objects.requireNonNull(out, "out");
    Objects.requireNonNull(err, "err");

    if (args.length == 0) {
      printUsage(err);
      return 2;
    }

    String subcommand = args[0];
    try {
      return switch (subcommand) {
        case "scan" -> runScan(args, out);
        case "scaffold" -> runScaffold(args, out);
        case "verify" -> runVerify(args, out);
        case "--help", "-h", "help" -> {
          printUsage(out);
          yield 0;
        }
        default -> {
          err.println("Unknown command: " + subcommand);
          printUsage(err);
          yield 2;
        }
      };
    } catch (ChartestException e) {
      err.println("Error [" + e.code() + "]: " + e.getMessage());
      return 2;
    }
  }

  private static int runScan(String[] args, PrintWriter out) {
    Path src = null;
    OutputFormat format = OutputFormat.MD;

    for (int i = 1; i < args.length; i++) {
      String arg = args[i];
      if ("--format".equals(arg)) {
        if (i + 1 >= args.length) {
          throw new ChartestException("MISSING_ARG", "Missing value for --format");
        }
        format = OutputFormat.parse(args[++i]);
      } else if (arg.startsWith("--")) {
        throw new ChartestException("UNKNOWN_FLAG", "Unknown option for scan: " + arg);
      } else if (src == null) {
        src = Path.of(arg);
      } else {
        throw new ChartestException("EXTRA_ARG", "Unexpected argument for scan: " + arg);
      }
    }

    if (src == null) {
      throw new ChartestException("MISSING_SRC", "Usage: chartest scan <src> [--format json|md]");
    }

    List<Finding> findings = SourceScanner.scan(src);
    out.print(ReportFormatter.format(findings, format));
    out.flush();
    return findings.isEmpty() ? 0 : 1;
  }

  private static int runScaffold(String[] args, PrintWriter out) {
    String fqcn = null;
    Path inputs = null;
    Path outDir = null;
    OutputFormat format = OutputFormat.JSON;

    for (int i = 1; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "--class" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --class");
          }
          fqcn = args[++i];
        }
        case "--inputs" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --inputs");
          }
          inputs = Path.of(args[++i]);
        }
        case "--out" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --out");
          }
          outDir = Path.of(args[++i]);
        }
        case "--format" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --format");
          }
          format = OutputFormat.parse(args[++i]);
        }
        default ->
            throw new ChartestException("UNKNOWN_FLAG", "Unknown option for scaffold: " + arg);
      }
    }

    if (fqcn == null || inputs == null || outDir == null) {
      throw new ChartestException(
          "MISSING_ARGS",
          "Usage: chartest scaffold --class <fqcn> --inputs <inputs.json> --out <dir>");
    }

    ScaffoldGenerator.ScaffoldResult result = ScaffoldGenerator.scaffold(fqcn, inputs, outDir);
    String normalizedTest = result.testFile().toString().replace('\\', '/');
    if (format == OutputFormat.JSON) {
      out.print(
          "{\n  \"status\": \"scaffolded\",\n  \"testFile\": \""
              + ReportFormatter.escapeJson(normalizedTest)
              + "\",\n  \"method\": \""
              + ReportFormatter.escapeJson(result.methodName())
              + "\",\n  \"cases\": "
              + result.caseIds().size()
              + "\n}\n");
    } else {
      out.print(
          "# Scaffold Complete\n\n- Test file: `"
              + normalizedTest
              + "`\n- Method: `"
              + result.methodName()
              + "`\n- Cases: "
              + result.caseIds().size()
              + "\n");
    }
    out.flush();
    return 0;
  }

  private static int runVerify(String[] args, PrintWriter out) {
    Path testDir = null;
    Path changed = null;
    OutputFormat format = OutputFormat.MD;

    for (int i = 1; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "--changed" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --changed");
          }
          changed = Path.of(args[++i]);
        }
        case "--format" -> {
          if (i + 1 >= args.length) {
            throw new ChartestException("MISSING_ARG", "Missing value for --format");
          }
          format = OutputFormat.parse(args[++i]);
        }
        default -> {
          if (arg.startsWith("--")) {
            throw new ChartestException("UNKNOWN_FLAG", "Unknown option for verify: " + arg);
          }
          if (testDir == null) {
            testDir = Path.of(arg);
          } else {
            throw new ChartestException("EXTRA_ARG", "Unexpected argument for verify: " + arg);
          }
        }
      }
    }

    if (testDir == null) {
      throw new ChartestException(
          "MISSING_TEST_DIR",
          "Usage: chartest verify <test-dir> [--changed files.txt] [--format json|md]");
    }

    List<Finding> findings = GoldenVerifier.verify(testDir, changed);
    out.print(ReportFormatter.format(findings, format));
    out.flush();
    return findings.isEmpty() ? 0 : 1;
  }

  private static void printUsage(PrintWriter writer) {
    writer.println("Usage: chartest <command> [options]");
    writer.println("Commands:");
    writer.println("  scan <src> [--format json|md]");
    writer.println(
        "  scaffold --class <fqcn> --inputs <inputs.json> --out <dir> [--format json|md]");
    writer.println("  verify <test-dir> [--changed <files.txt>] [--format json|md]");
    writer.flush();
  }
}
