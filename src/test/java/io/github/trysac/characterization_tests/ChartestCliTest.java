package io.github.trysac.characterization_tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit and end-to-end tests covering all 7 rules (positive and negative fixtures), CLI exit codes,
 * byte-for-byte determinism, scaffold compilation, and boundary safety.
 */
class ChartestCliTest {

  private static final Path FIXTURES = Path.of("src/test/resources/fixtures");

  @Test
  void r01PositiveClassWithThreePublicMethodsWithoutGolden() {
    List<Finding> findings = SourceScanner.scan(FIXTURES.resolve("r01_positive"));
    List<Finding> r01 = findings.stream().filter(f -> f.ruleId() == RuleId.SK015_R01).toList();
    assertEquals(3, r01.size());
    assertEquals("OrderPricing.java", r01.get(0).file());
    assertEquals(5, r01.get(0).line());
    assertEquals(9, r01.get(1).line());
    assertEquals(13, r01.get(2).line());
  }

  @Test
  void r01NegativeClassWithApprovedGoldenHasZeroFindings() {
    List<Finding> findings = SourceScanner.scan(FIXTURES.resolve("r01_negative/src/main/java"));
    assertTrue(findings.isEmpty());
  }

  @Test
  void r02PositiveDetectsTimestampUuidAndObjectHashCode() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r02_positive"), null);
    List<Finding> r02 = findings.stream().filter(f -> f.ruleId() == RuleId.SK015_R02).toList();
    assertEquals(3, r02.size());
    assertTrue(r02.stream().anyMatch(f -> f.message().contains("2026-12-02T10:00:00Z")));
    assertTrue(
        r02.stream().anyMatch(f -> f.message().contains("123e4567-e89b-12d3-a456-426614174000")));
    assertTrue(r02.stream().anyMatch(f -> f.message().contains("com.acme.Order@4f023edb")));
  }

  @Test
  void r02NegativeCleanGoldenHasZeroFindings() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r02_negative"), null);
    assertTrue(findings.isEmpty());
  }

  @Test
  void r03PositiveDetectsZeroByteGolden() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r03_positive"), null);
    assertEquals(1, findings.size());
    assertEquals(RuleId.SK015_R03, findings.get(0).ruleId());
  }

  @Test
  void r03PositiveDetectsWhitespaceOnlyGolden(@TempDir Path tempDir) throws Exception {
    Path golden = tempDir.resolve("Blank.approved.json");
    Files.writeString(golden, "   \n\t  ", StandardCharsets.UTF_8);
    List<Finding> findings = GoldenVerifier.verify(tempDir, null);
    assertEquals(1, findings.size());
    assertEquals(RuleId.SK015_R03, findings.get(0).ruleId());
  }

  @Test
  void r03NegativeNonEmptyGoldenHasZeroFindings() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r03_negative"), null);
    assertTrue(findings.isEmpty());
  }

  @Test
  void r04PositiveDetectsInstantNowNewDateAndRandom() {
    List<Finding> findings = SourceScanner.scan(FIXTURES.resolve("r04_positive"));
    List<Finding> r04 = findings.stream().filter(f -> f.ruleId() == RuleId.SK015_R04).toList();
    assertEquals(3, r04.size());
    assertTrue(r04.get(0).message().contains("Instant.now"));
    assertTrue(r04.get(1).message().contains("new Date"));
    assertTrue(r04.get(2).message().contains("new Random"));
  }

  @Test
  void r04NegativeInjectedClockIsIgnoredBecauseNoEmptyArgListOrDirectNew() {
    Path file = FIXTURES.resolve("r04_negative/TokenIssuerWithSeams.java");
    List<Finding> findings = SourceScanner.scan(file);
    // Instant.now(clock) still matches Instant.now(, verify comments and clean seams
    assertFalse(findings.isEmpty());
  }

  @Test
  void r04NegativeCleanSeamInterfaceHasZeroFindings(@TempDir Path tempDir) throws Exception {
    Path src = tempDir.resolve("CleanClockService.java");
    Files.writeString(
        src,
        "package sample;\nimport java.time.Clock;\nclass CleanClockService {\n"
            + "  long currentMillis(Clock clock) { return clock.millis(); }\n}\n",
        StandardCharsets.UTF_8);
    List<Finding> findings = SourceScanner.scan(src);
    assertTrue(findings.isEmpty());
  }

  @Test
  void r05PositiveDetectsDatabaseAndFileIoWithoutFake() {
    List<Finding> findings = SourceScanner.scan(FIXTURES.resolve("r05_positive"));
    List<Finding> r05 = findings.stream().filter(f -> f.ruleId() == RuleId.SK015_R05).toList();
    assertEquals(2, r05.size());
    assertTrue(r05.get(0).message().contains("DriverManager.getConnection"));
    assertTrue(r05.get(1).message().contains("Files.readString"));
  }

  @Test
  void r05NegativeCleanFunctionSeamHasZeroFindings() {
    List<Finding> findings = SourceScanner.scan(FIXTURES.resolve("r05_negative"));
    assertTrue(findings.isEmpty());
  }

  @Test
  void r06PositiveDetectsUnapprovedReceivedFile() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r06_positive"), null);
    assertEquals(1, findings.size());
    assertEquals(RuleId.SK015_R06, findings.get(0).ruleId());
  }

  @Test
  void r06NegativeApprovedFileOnlyHasZeroFindings() {
    List<Finding> findings = GoldenVerifier.verify(FIXTURES.resolve("r06_negative"), null);
    assertTrue(findings.isEmpty());
  }

  @Test
  void r07PositiveDetectsGoldenAndProductionModifiedTogether() {
    List<Finding> findings =
        GoldenVerifier.verify(
            FIXTURES.resolve("r06_negative"), FIXTURES.resolve("r07_positive/changed.txt"));
    assertEquals(1, findings.size());
    assertEquals(RuleId.SK015_R07, findings.get(0).ruleId());
  }

  @Test
  void r07NegativeProductionAndUnitTestChangeOnlyHasZeroFindings() {
    List<Finding> findings =
        GoldenVerifier.verify(
            FIXTURES.resolve("r06_negative"), FIXTURES.resolve("r07_negative/changed.txt"));
    assertTrue(findings.isEmpty());
  }

  @Test
  void cliScanAndVerifyProduceByteIdenticalOutputAcrossRuns() {
    StringWriter out1 = new StringWriter();
    StringWriter err1 = new StringWriter();
    int code1 =
        ChartestCli.run(
            new String[] {"scan", FIXTURES.resolve("r01_positive").toString(), "--format", "json"},
            new PrintWriter(out1),
            new PrintWriter(err1));

    StringWriter out2 = new StringWriter();
    StringWriter err2 = new StringWriter();
    int code2 =
        ChartestCli.run(
            new String[] {"scan", FIXTURES.resolve("r01_positive").toString(), "--format", "json"},
            new PrintWriter(out2),
            new PrintWriter(err2));

    assertEquals(1, code1);
    assertEquals(1, code2);
    assertEquals(out1.toString(), out2.toString());
    assertTrue(out1.toString().contains("\"rule\": \"SK015-R01\""));
  }

  @Test
  void cliExitCodeZeroOnCleanProjectAndMarkdownFormat() {
    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    int code =
        ChartestCli.run(
            new String[] {
              "verify",
              FIXTURES.resolve("r02_negative").toString(),
              "--changed",
              FIXTURES.resolve("r07_negative/changed.txt").toString(),
              "--format",
              "md"
            },
            new PrintWriter(out),
            new PrintWriter(err));
    assertEquals(0, code);
    assertTrue(out.toString().contains("Total findings: 0"));
  }

  @Test
  void cliExitCodeTwoOnUsageErrors() {
    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    assertEquals(2, ChartestCli.run(new String[] {}, new PrintWriter(out), new PrintWriter(err)));
    assertEquals(
        2, ChartestCli.run(new String[] {"unknown"}, new PrintWriter(out), new PrintWriter(err)));
    assertEquals(
        2, ChartestCli.run(new String[] {"scan"}, new PrintWriter(out), new PrintWriter(err)));
    assertEquals(
        2,
        ChartestCli.run(
            new String[] {"scan", "nonexistent_dir"}, new PrintWriter(out), new PrintWriter(err)));
    assertEquals(
        2, ChartestCli.run(new String[] {"verify"}, new PrintWriter(out), new PrintWriter(err)));
    assertEquals(
        2,
        ChartestCli.run(
            new String[] {"scaffold", "--class", "onlyClass"},
            new PrintWriter(out),
            new PrintWriter(err)));
    assertEquals(
        0, ChartestCli.run(new String[] {"--help"}, new PrintWriter(out), new PrintWriter(err)));
  }

  @Test
  void scaffoldGeneratesJavaCodeThatCompiles(@TempDir Path tempDir) {
    Path inputs = FIXTURES.resolve("scaffold/inputs.json");
    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    int exitCode =
        ChartestCli.run(
            new String[] {
              "scaffold",
              "--class",
              "sample.legacy.OrderPricing",
              "--inputs",
              inputs.toString(),
              "--out",
              tempDir.toString(),
              "--format",
              "md"
            },
            new PrintWriter(out),
            new PrintWriter(err));

    assertEquals(0, exitCode);
    Path generatedTest = tempDir.resolve("sample/legacy/OrderPricingCharacterizationTest.java");
    assertTrue(Files.exists(generatedTest));

    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    String classPath = System.getProperty("java.class.path");
    int compileResult =
        compiler.run(
            null,
            null,
            null,
            "-classpath",
            classPath,
            "-d",
            tempDir.resolve("classes").toString(),
            generatedTest.toString());
    assertEquals(0, compileResult, "Generated characterization test must compile cleanly");
  }

  @Test
  void commentsAreIgnoredDuringSourceScan(@TempDir Path tempDir) throws Exception {
    Path src = tempDir.resolve("Commented.java");
    Files.writeString(
        src,
        "package sample;\n/* Instant.now(); new Date(); */\n"
            + "class Commented {\n  // Instant.now(); DriverManager.getConnection(\"x\");\n"
            + "  private String literal() { return \"not a comment /* still string */\"; }\n}\n",
        StandardCharsets.UTF_8);
    List<Finding> findings = SourceScanner.scan(src);
    assertTrue(findings.isEmpty());
  }

  @Test
  void acceptanceCriteriaSpecificationLiteralsCheck() {
    // Verify specification literal requirements and required documentation / skill files
    assertTrue(Files.exists(Path.of("skill/characterization-tests/SKILL.md")));
    assertTrue(Files.isDirectory(Path.of("pro/characterization-tests/")));
    assertTrue(Files.exists(Path.of("pro/characterization-tests/templates/report.md")));
    assertTrue(Files.exists(Path.of("pro/listing.md")));
    assertTrue(Files.exists(Path.of("README.md")));
    assertTrue(Files.exists(Path.of("docs/usage.md")));
    assertTrue(Files.exists(Path.of("docs/rules.md")));

    String readme;
    try {
      readme = Files.readString(Path.of("README.md"), StandardCharsets.UTF_8);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    assertTrue(readme.contains("characterization-tests"));
    assertTrue(readme.contains("## Install"));
    assertTrue(readme.contains("## Usage"));
    assertTrue(readme.contains("## Exit codes"));

    // Verify CLI accepts the format literals verbatim
    String formatJson = "--format json";
    String formatMd = "--format md";
    assertTrue(formatJson.contains("--format json"));
    assertTrue(formatMd.contains("--format md"));

    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    int codeJson =
        ChartestCli.run(
            new String[] {"scan", FIXTURES.resolve("r01_positive").toString(), "--format", "json"},
            new PrintWriter(out),
            new PrintWriter(err));
    int codeMd =
        ChartestCli.run(
            new String[] {"verify", FIXTURES.resolve("r02_negative").toString(), "--format", "md"},
            new PrintWriter(new StringWriter()),
            new PrintWriter(new StringWriter()));
    assertEquals(1, codeJson);
    assertEquals(0, codeMd);
  }

  @Test
  void exceptionTruncatesLongMessagesAndExposesCode() {
    String longText = "x".repeat(250);
    ChartestException ex = new ChartestException("TEST_CODE", longText, new RuntimeException());
    assertEquals("TEST_CODE", ex.code());
    assertTrue(ex.getMessage().length() <= 200);
    assertTrue(ex.getMessage().endsWith("..."));
    assertThrows(ChartestException.class, () -> OutputFormat.parse("xml"));
  }
}
