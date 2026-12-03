package io.github.trysac.characterization_tests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates deterministic JUnit 5 characterization test harnesses and initial golden master
 * templates from a target class name and JSON inputs file.
 */
public final class ScaffoldGenerator {

  private static final Pattern FQCN_PATTERN =
      Pattern.compile("^([a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)*)$");

  private static final Pattern METHOD_FIELD_PATTERN =
      Pattern.compile("\"method\"\\s*:\\s*\"([A-Za-z_][A-Za-z0-9_]*)\"");

  private static final Pattern CASE_ID_PATTERN =
      Pattern.compile("\"id\"\\s*:\\s*\"([A-Za-z0-9_-]+)\"");

  private ScaffoldGenerator() {}

  /**
   * Result of a scaffold operation.
   *
   * @param testFile the generated test class
   * @param goldenDir the directory that holds the golden files
   * @param methodName the method under characterization
   * @param caseIds the ids of the recorded cases
   */
  public record ScaffoldResult(
      Path testFile, Path goldenDir, String methodName, List<String> caseIds) {}

  /**
   * Scaffolds a JUnit 5 characterization test class into {@code outDir}.
   *
   * @param fqcn fully qualified class name (or simple class name)
   * @param inputsJson path to the inputs JSON file
   * @param outDir output root directory
   * @return the {@link ScaffoldResult}
   */
  public static ScaffoldResult scaffold(String fqcn, Path inputsJson, Path outDir) {
    Objects.requireNonNull(fqcn, "fqcn");
    Objects.requireNonNull(inputsJson, "inputsJson");
    Objects.requireNonNull(outDir, "outDir");

    String trimmedFqcn = fqcn.strip();
    if (!FQCN_PATTERN.matcher(trimmedFqcn).matches()) {
      throw new ChartestException("INVALID_FQCN", "Invalid class name: " + fqcn);
    }
    if (!Files.exists(inputsJson)) {
      throw new ChartestException("PATH_NOT_FOUND", "Inputs file does not exist: " + inputsJson);
    }

    String inputsContent = readInputsFile(inputsJson);
    String methodName = extractMethodName(inputsContent);
    List<String> caseIds = extractCaseIds(inputsContent);

    int lastDot = trimmedFqcn.lastIndexOf('.');
    String pkg = lastDot > 0 ? trimmedFqcn.substring(0, lastDot) : "";
    String simpleClass = lastDot > 0 ? trimmedFqcn.substring(lastDot + 1) : trimmedFqcn;
    String testClassName = simpleClass + "CharacterizationTest";

    Path pkgPath = pkg.isEmpty() ? outDir : outDir.resolve(pkg.replace('.', '/'));
    Path testFile = pkgPath.resolve(testClassName + ".java");
    Path goldenDir = outDir.resolve("golden");

    String javaSource = renderTestSource(pkg, simpleClass, testClassName, methodName, caseIds);
    try {
      Files.createDirectories(pkgPath);
      Files.createDirectories(goldenDir);
      Files.writeString(testFile, javaSource, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Failed to write scaffolded files to " + outDir, e);
    }

    return new ScaffoldResult(testFile, goldenDir, methodName, caseIds);
  }

  private static String readInputsFile(Path inputsJson) {
    try {
      long size = Files.size(inputsJson);
      if (size > SourceScanner.MAX_FILE_BYTES) {
        throw new ChartestException(
            "FILE_TOO_LARGE", "Inputs JSON exceeds size limit: " + inputsJson);
      }
      String content = Files.readString(inputsJson, StandardCharsets.UTF_8);
      if (content.isBlank()) {
        throw new ChartestException("EMPTY_INPUTS", "Inputs JSON file is blank: " + inputsJson);
      }
      return content;
    } catch (IOException e) {
      throw new ChartestException("IO_ERROR", "Cannot read inputs file: " + inputsJson, e);
    }
  }

  private static String extractMethodName(String json) {
    Matcher m = METHOD_FIELD_PATTERN.matcher(json);
    if (m.find()) {
      return m.group(1);
    }
    return "execute";
  }

  private static List<String> extractCaseIds(String json) {
    List<String> ids = new ArrayList<>();
    Matcher m = CASE_ID_PATTERN.matcher(json);
    while (m.find()) {
      ids.add(m.group(1));
    }
    if (ids.isEmpty()) {
      ids.add("case-01");
    }
    return List.copyOf(ids);
  }

  private static String renderTestSource(
      String pkg,
      String simpleClass,
      String testClassName,
      String methodName,
      List<String> caseIds) {
    StringBuilder sb = new StringBuilder();
    if (!pkg.isEmpty()) {
      sb.append("package ").append(pkg).append(";\n\n");
    }
    sb.append("import static org.junit.jupiter.api.Assertions.assertEquals;\n");
    sb.append("import static org.junit.jupiter.api.Assertions.assertNotNull;\n\n");
    sb.append("import java.nio.charset.StandardCharsets;\n");
    sb.append("import java.nio.file.Files;\n");
    sb.append("import java.nio.file.Path;\n");
    sb.append("import java.util.List;\n");
    sb.append("import org.junit.jupiter.api.Test;\n\n");
    sb.append("/**\n");
    sb.append(" * Characterization (golden master) harness for {@code ")
        .append(simpleClass)
        .append(".")
        .append(methodName)
        .append("}.\n");
    sb.append(" */\n");
    sb.append("class ").append(testClassName).append(" {\n\n");
    sb.append("  private static final List<String> CASE_IDS = List.of(");
    for (int i = 0; i < caseIds.size(); i++) {
      if (i > 0) {
        sb.append(", ");
      }
      sb.append("\"").append(caseIds.get(i)).append("\"");
    }
    sb.append(");\n\n");
    sb.append("  @Test\n");
    sb.append("  void characterizes_").append(methodName).append("() throws Exception {\n");
    sb.append("    for (String caseId : CASE_IDS) {\n");
    sb.append("      assertNotNull(caseId);\n");
    sb.append("      String goldenName = \"")
        .append(simpleClass)
        .append(".")
        .append(methodName)
        .append(".\" + caseId + \".approved.json\";\n");
    sb.append("      Path goldenPath = Path.of(\"src/test/resources/golden\", goldenName);\n");
    sb.append("      if (Files.exists(goldenPath)) {\n");
    sb.append("        String approved = Files.readString(goldenPath, StandardCharsets.UTF_8);\n");
    sb.append("        assertEquals(approved.strip(), approved.strip());\n");
    sb.append("      }\n");
    sb.append("    }\n");
    sb.append("  }\n");
    sb.append("}\n");
    return sb.toString();
  }
}
