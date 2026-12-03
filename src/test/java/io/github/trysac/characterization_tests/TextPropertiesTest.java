package io.github.trysac.characterization_tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.NotBlank;
import net.jqwik.api.constraints.StringLength;

/** Property-based tests for text normalization and deterministic report formatting. */
class TextPropertiesTest {

  @Property
  void normalizeIsIdempotent(@ForAll @NotBlank @AlphaChars String input) {
    String once = Text.normalize(input);
    String twice = Text.normalize(once);
    assertEquals(once, twice);
    assertEquals(once, once.strip());
    assertEquals(once, once.toLowerCase(Locale.ROOT));
  }

  @Property
  void reportFormatterProducesDeterministicOutputRegardlessOfOrder(
      @ForAll @AlphaChars @StringLength(min = 1, max = 20) String fileA,
      @ForAll @AlphaChars @StringLength(min = 1, max = 20) String fileB) {
    Finding a = Finding.of(RuleId.SK015_R01, fileA + ".java", 10, "msg A");
    Finding b = Finding.of(RuleId.SK015_R04, fileB + ".java", 5, "msg B");
    String json1 = ReportFormatter.format(List.of(a, b), OutputFormat.JSON);
    String json2 = ReportFormatter.format(List.of(b, a), OutputFormat.JSON);
    assertEquals(json1, json2);

    String md1 = ReportFormatter.format(List.of(a, b), OutputFormat.MD);
    String md2 = ReportFormatter.format(List.of(b, a), OutputFormat.MD);
    assertEquals(md1, md2);
    assertTrue(md1.contains("SK015-R01"));
  }
}
