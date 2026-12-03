package io.github.trysac.characterization_tests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Verifies golden master files and changesets for rules SK015-R02, SK015-R03, SK015-R06, and
 * SK015-R07. Never reads or prints data outside the specified directories/files.
 */
public final class GoldenVerifier {

  private static final Pattern ISO_TIMESTAMP_PATTERN =
      Pattern.compile(
          "\\b\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?(?:Z|[+-]\\d{2}:\\d{2})\\b");

  private static final Pattern UUID_PATTERN =
      Pattern.compile(
          "\\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\b");

  private static final Pattern OBJECT_HASHCODE_PATTERN =
      Pattern.compile("\\b(?:[a-z_][a-z0-9_]*\\.)+[A-Z][A-Za-z0-9_$]*@[0-9a-fA-F]{5,8}\\b");

  private GoldenVerifier() {}

  /**
   * Verifies a test directory and optional changed-files list.
   *
   * @param testDir the test or golden directory to inspect
   * @param changedFilesPath optional file listing modified paths in the current change
   * @return deterministic list of findings
   */
  public static List<Finding> verify(Path testDir, Path changedFilesPath) {
    Objects.requireNonNull(testDir, "testDir");
    if (!Files.exists(testDir)) {
      throw new ChartestException("PATH_NOT_FOUND", "Test directory does not exist: " + testDir);
    }
    Path normalizedTestRoot = testDir.toAbsolutePath().normalize();
    Path baseDir = Files.isDirectory(testDir) ? testDir : testDir.getParent();
    if (baseDir == null) {
      baseDir = Path.of(".");
    }

    List<Finding> findings = new ArrayList<>();
    List<Path> files = collectFilesWithin(testDir, normalizedTestRoot);

    for (Path file : files) {
      String fileName = file.getFileName().toString();
      String relPath = SourceScanner.normalizePath(baseDir, file);

      if (isReceivedFile(fileName)) {
        findings.add(
            Finding.of(
                RuleId.SK015_R06,
                relPath,
                1,
                "Unapproved .received file '" + fileName + "' must be reviewed or removed"));
      }

      if (isGoldenFile(file, fileName)) {
        verifyGoldenFileContent(file, relPath, findings);
      }
    }

    if (changedFilesPath != null) {
      verifyChangedFiles(changedFilesPath, findings);
    }

    return findings.stream().sorted().toList();
  }

  private static List<Path> collectFilesWithin(Path testDir, Path normalizedRoot) {
    if (Files.isRegularFile(testDir)) {
      return List.of(testDir);
    }
    try (Stream<Path> stream = Files.walk(testDir, SourceScanner.MAX_DEPTH)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> p.toAbsolutePath().normalize().startsWith(normalizedRoot))
          .sorted(Comparator.comparing(Path::toString))
          .toList();
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Failed to walk test directory: " + testDir, e);
    }
  }

  private static boolean isReceivedFile(String fileName) {
    return fileName.endsWith(".received")
        || fileName.endsWith(".received.json")
        || fileName.endsWith(".received.txt")
        || fileName.contains(".received.");
  }

  private static boolean isGoldenFile(Path file, String fileName) {
    if (isReceivedFile(fileName)) {
      return false;
    }
    if (fileName.endsWith(".approved.json")
        || fileName.endsWith(".approved.txt")
        || fileName.endsWith(".approved")
        || fileName.endsWith(".golden")
        || fileName.endsWith(".golden.json")) {
      return true;
    }
    for (Path part : file) {
      if ("golden".equals(part.toString())) {
        return fileName.endsWith(".json") || fileName.endsWith(".txt");
      }
    }
    return false;
  }

  private static void verifyGoldenFileContent(Path file, String relPath, List<Finding> findings) {
    long size;
    try {
      size = Files.size(file);
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Cannot read golden file size: " + file, e);
    }
    if (size > SourceScanner.MAX_FILE_BYTES) {
      throw new ChartestException("FILE_TOO_LARGE", "Golden file exceeds size limit: " + file);
    }
    if (size == 0L) {
      findings.add(Finding.of(RuleId.SK015_R03, relPath, 1, "Golden file is empty (0 bytes)"));
      return;
    }

    List<String> lines;
    try {
      lines = Files.readAllLines(file, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Cannot read golden file: " + file, e);
    }

    boolean allBlank = lines.stream().allMatch(String::isBlank);
    if (allBlank) {
      findings.add(
          Finding.of(RuleId.SK015_R03, relPath, 1, "Golden file contains only whitespace"));
      return;
    }

    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String line = lines.get(i);

      Matcher tsMatcher = ISO_TIMESTAMP_PATTERN.matcher(line);
      if (tsMatcher.find()) {
        findings.add(
            Finding.of(
                RuleId.SK015_R02,
                relPath,
                lineNum,
                "Golden contains nondeterministic timestamp '" + tsMatcher.group(0) + "'"));
      }

      Matcher uuidMatcher = UUID_PATTERN.matcher(line);
      if (uuidMatcher.find()) {
        findings.add(
            Finding.of(
                RuleId.SK015_R02,
                relPath,
                lineNum,
                "Golden contains nondeterministic UUID '" + uuidMatcher.group(0) + "'"));
      }

      Matcher hashMatcher = OBJECT_HASHCODE_PATTERN.matcher(line);
      if (hashMatcher.find()) {
        findings.add(
            Finding.of(
                RuleId.SK015_R02,
                relPath,
                lineNum,
                "Golden contains default Object.hashCode '" + hashMatcher.group(0) + "'"));
      }
    }
  }

  private static void verifyChangedFiles(Path changedFilesPath, List<Finding> findings) {
    if (!Files.exists(changedFilesPath)) {
      throw new ChartestException(
          "PATH_NOT_FOUND", "Changed files list does not exist: " + changedFilesPath);
    }
    long size;
    try {
      size = Files.size(changedFilesPath);
    } catch (IOException e) {
      throw new ChartestException(
          "IO_ERROR", "Cannot read changed files list size: " + changedFilesPath, e);
    }
    if (size > SourceScanner.MAX_FILE_BYTES) {
      throw new ChartestException(
          "FILE_TOO_LARGE", "Changed files list exceeds size limit: " + changedFilesPath);
    }

    List<String> lines;
    try {
      lines = Files.readAllLines(changedFilesPath, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new ChartestException(
          "IO_ERROR", "Cannot read changed files list: " + changedFilesPath, e);
    }

    boolean hasProdChange = false;
    List<ChangedEntry> goldenEntries = new ArrayList<>();

    for (int i = 0; i < lines.size(); i++) {
      String trimmed = lines.get(i).strip().replace('\\', '/');
      if (trimmed.isEmpty() || trimmed.startsWith("#")) {
        continue;
      }
      if (isProductionCodePath(trimmed)) {
        hasProdChange = true;
      }
      if (isGoldenPath(trimmed)) {
        goldenEntries.add(new ChangedEntry(trimmed, i + 1));
      }
    }

    if (hasProdChange && !goldenEntries.isEmpty()) {
      for (ChangedEntry entry : goldenEntries) {
        findings.add(
            Finding.of(
                RuleId.SK015_R07,
                entry.path(),
                entry.line(),
                "Golden file '"
                    + entry.path()
                    + "' modified in the same changeset as production code"));
      }
    }
  }

  private static boolean isProductionCodePath(String path) {
    if (path.contains("src/test/") || path.startsWith("test/") || path.contains("/golden/")) {
      return false;
    }
    return path.endsWith(".java") && (path.contains("src/main/") || !path.contains("Test.java"));
  }

  private static boolean isGoldenPath(String path) {
    return path.contains("/golden/")
        || path.startsWith("golden/")
        || path.endsWith(".approved.json")
        || path.endsWith(".approved.txt")
        || path.endsWith(".approved")
        || path.endsWith(".golden")
        || path.endsWith(".golden.json");
  }

  private record ChangedEntry(String path, int line) {}
}
