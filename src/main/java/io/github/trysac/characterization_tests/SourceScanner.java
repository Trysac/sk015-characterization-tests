package io.github.trysac.characterization_tests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Scans Java source code for missing golden masters (SK015-R01), clock/random usage without seams
 * (SK015-R04), and external I/O usage without fakes (SK015-R05).
 */
public final class SourceScanner {

  /** Maximum file size in bytes accepted for scanning (1 MiB). */
  public static final long MAX_FILE_BYTES = 1024L * 1024L;

  /** Maximum directory traversal depth. */
  public static final int MAX_DEPTH = 32;

  private static final Pattern CLASS_NAME_PATTERN =
      Pattern.compile("\\b(?:class|record|enum)\\s+([A-Za-z_][A-Za-z0-9_]*)\\b");

  private static final Pattern PUBLIC_METHOD_PATTERN =
      Pattern.compile(
          "^\\s*public\\s+(?:static\\s+)?(?:final\\s+)?(?:synchronized\\s+)?(?:<[^>]+>\\s+)?"
              + "(?!class\\b|interface\\b|enum\\b|record\\b)([A-Za-z_][A-Za-z0-9_<>,\\[\\]\\.?\\s]*?)\\s+"
              + "([A-Za-z_][A-Za-z0-9_]*)\\s*\\(");

  private static final Pattern R04_PATTERN =
      Pattern.compile(
          "\\b(?:Instant\\.now|LocalDateTime\\.now|LocalDate\\.now|ZonedDateTime\\.now|OffsetDateTime\\.now|System\\.currentTimeMillis|System\\.nanoTime|UUID\\.randomUUID|Math\\.random)\\s*\\("
              + "|\\bnew\\s+(?:java\\.util\\.)?(?:Date|Random|SecureRandom)\\s*\\("
              + "|\\bThreadLocalRandom\\.current\\s*\\(");

  private static final Pattern R05_PATTERN =
      Pattern.compile(
          "\\b(?:DriverManager\\.getConnection|HttpClient\\.newHttpClient|Files\\.(?:readString|readAllBytes|readAllLines|write|writeString|newInputStream|newOutputStream|lines|Delete))\\s*\\("
              + "|\\bnew\\s+(?:java\\.io\\.|java\\.net\\.)?(?:FileInputStream|FileOutputStream|FileReader|FileWriter|RandomAccessFile|Socket|ServerSocket|URL)\\s*\\(");

  private SourceScanner() {}

  /**
   * Scans a source directory or single Java file.
   *
   * @param srcPath the path to scan
   * @return deterministic list of findings
   */
  public static List<Finding> scan(Path srcPath) {
    Objects.requireNonNull(srcPath, "srcPath");
    if (!Files.exists(srcPath)) {
      throw new ChartestException("PATH_NOT_FOUND", "Source path does not exist: " + srcPath);
    }
    Path baseDir = Files.isDirectory(srcPath) ? srcPath : srcPath.getParent();
    if (baseDir == null) {
      baseDir = Path.of(".");
    }
    Set<String> knownGoldenKeys = discoverGoldenKeys(srcPath);
    List<Path> javaFiles = collectJavaFiles(srcPath);
    List<Finding> findings = new ArrayList<>();
    for (Path file : javaFiles) {
      scanJavaFile(file, baseDir, knownGoldenKeys, findings);
    }
    return findings.stream().sorted().toList();
  }

  static String normalizePath(Path baseDir, Path target) {
    Path rel = target;
    if (baseDir != null && target.startsWith(baseDir)) {
      rel = baseDir.relativize(target);
      if (rel.toString().isEmpty()) {
        rel = target.getFileName();
      }
    }
    return rel.toString().replace('\\', '/');
  }

  private static List<Path> collectJavaFiles(Path root) {
    if (Files.isRegularFile(root)) {
      return List.of(root);
    }
    try (Stream<Path> stream = Files.walk(root, MAX_DEPTH)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().endsWith(".java"))
          .sorted(Comparator.comparing(Path::toString))
          .toList();
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Failed to list Java files under " + root, e);
    }
  }

  private static Set<String> discoverGoldenKeys(Path srcPath) {
    Set<String> keys = new HashSet<>();
    List<Path> rootsToSearch = new ArrayList<>();
    rootsToSearch.add(srcPath);
    Path current = srcPath.toAbsolutePath().normalize();
    for (int i = 0; i < 4 && current != null; i++) {
      Path candidateTest = current.resolve("src/test/resources/golden");
      Path candidateGolden = current.resolve("golden");
      if (Files.isDirectory(candidateTest)) {
        rootsToSearch.add(candidateTest);
      }
      if (Files.isDirectory(candidateGolden)) {
        rootsToSearch.add(candidateGolden);
      }
      current = current.getParent();
    }
    for (Path root : rootsToSearch) {
      if (!Files.exists(root)) {
        continue;
      }
      try (Stream<Path> stream = Files.walk(root, MAX_DEPTH)) {
        stream
            .filter(Files::isRegularFile)
            .map(p -> p.getFileName().toString())
            .filter(name -> name.endsWith(".approved.json") || name.endsWith(".golden.json"))
            .forEach(keys::add);
      } catch (IOException ignored) {
        // Ignore inaccessible sibling directories
      }
    }
    return keys;
  }

  private static void scanJavaFile(
      Path file, Path baseDir, Set<String> knownGoldenKeys, List<Finding> findings) {
    long size;
    try {
      size = Files.size(file);
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Cannot read file size: " + file, e);
    }
    if (size > MAX_FILE_BYTES) {
      throw new ChartestException("FILE_TOO_LARGE", "File exceeds size limit: " + file);
    }

    List<String> lines;
    try {
      lines = Files.readAllLines(file, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Cannot read file: " + file, e);
    }

    String relPath = normalizePath(baseDir, file);
    String className = extractClassName(file, lines);
    boolean inBlockComment = false;

    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String rawLine = lines.get(i);
      String codeLine = stripComments(rawLine, inBlockComment);
      inBlockComment = updateBlockCommentState(rawLine, inBlockComment);
      if (codeLine.isBlank()) {
        continue;
      }

      Matcher methodMatcher = PUBLIC_METHOD_PATTERN.matcher(codeLine);
      if (methodMatcher.find()) {
        String methodName = methodMatcher.group(2);
        if (!methodName.equals(className)
            && !hasGoldenFor(className, methodName, knownGoldenKeys)) {
          findings.add(
              Finding.of(
                  RuleId.SK015_R01,
                  relPath,
                  lineNum,
                  "Public method '"
                      + className
                      + "."
                      + methodName
                      + "' has no golden master (.approved.json)"));
        }
      }

      Matcher r04Matcher = R04_PATTERN.matcher(codeLine);
      if (r04Matcher.find()) {
        String token = r04Matcher.group(0).replaceAll("\\s*\\($", "").strip();
        findings.add(
            Finding.of(
                RuleId.SK015_R04,
                relPath,
                lineNum,
                "Direct clock or random call '"
                    + token
                    + "' without an injected seam (Clock or RandomGenerator)"));
      }

      Matcher r05Matcher = R05_PATTERN.matcher(codeLine);
      if (r05Matcher.find()) {
        String token = r05Matcher.group(0).replaceAll("\\s*\\($", "").strip();
        findings.add(
            Finding.of(
                RuleId.SK015_R05,
                relPath,
                lineNum,
                "Direct external I/O '" + token + "' without a fake or repository seam"));
      }
    }
  }

  private static boolean hasGoldenFor(
      String className, String methodName, Set<String> knownGoldenKeys) {
    String exactPrefix = className + "." + methodName + ".";
    String dashPrefix = className + "-" + methodName + ".";
    String methodOnly = methodName + ".approved.json";
    String classApproved = className + ".approved.json";
    for (String key : knownGoldenKeys) {
      if (key.startsWith(exactPrefix)
          || key.startsWith(dashPrefix)
          || key.equals(methodOnly)
          || key.equals(classApproved)) {
        return true;
      }
    }
    return false;
  }

  private static String extractClassName(Path file, List<String> lines) {
    for (String line : lines) {
      Matcher m = CLASS_NAME_PATTERN.matcher(line);
      if (m.find()) {
        return m.group(1);
      }
    }
    String fileName = file.getFileName().toString();
    int dot = fileName.lastIndexOf('.');
    return dot > 0 ? fileName.substring(0, dot) : fileName;
  }

  private static String stripComments(String line, boolean inBlockComment) {
    StringBuilder out = new StringBuilder();
    int i = 0;
    boolean block = inBlockComment;
    boolean inString = false;
    while (i < line.length()) {
      if (block) {
        int end = line.indexOf("*/", i);
        if (end == -1) {
          break;
        }
        block = false;
        i = end + 2;
      } else if (inString) {
        char c = line.charAt(i);
        out.append(c);
        if (c == '\\' && i + 1 < line.length()) {
          out.append(line.charAt(i + 1));
          i += 2;
          continue;
        }
        if (c == '"') {
          inString = false;
        }
        i++;
      } else {
        if (i + 1 < line.length() && line.charAt(i) == '/' && line.charAt(i + 1) == '/') {
          break;
        }
        if (i + 1 < line.length() && line.charAt(i) == '/' && line.charAt(i + 1) == '*') {
          block = true;
          i += 2;
          continue;
        }
        char c = line.charAt(i);
        if (c == '"') {
          inString = true;
        }
        out.append(c);
        i++;
      }
    }
    return out.toString();
  }

  private static boolean updateBlockCommentState(String line, boolean inBlockComment) {
    int i = 0;
    boolean block = inBlockComment;
    boolean inString = false;
    while (i < line.length()) {
      if (block) {
        int end = line.indexOf("*/", i);
        if (end == -1) {
          return true;
        }
        block = false;
        i = end + 2;
      } else if (inString) {
        char c = line.charAt(i);
        if (c == '\\' && i + 1 < line.length()) {
          i += 2;
          continue;
        }
        if (c == '"') {
          inString = false;
        }
        i++;
      } else {
        if (i + 1 < line.length() && line.charAt(i) == '/' && line.charAt(i + 1) == '/') {
          return false;
        }
        if (i + 1 < line.length() && line.charAt(i) == '/' && line.charAt(i + 1) == '*') {
          block = true;
          i += 2;
          continue;
        }
        if (line.charAt(i) == '"') {
          inString = true;
        }
        i++;
      }
    }
    return block;
  }
}
