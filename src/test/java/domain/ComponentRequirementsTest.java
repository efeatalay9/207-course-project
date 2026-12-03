package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComponentRequirementsTest {
  @Test
  void verifiedRulesRequireDistinctMethodsAndEvidenceAndTakeDefensiveCopies() {
    List<String> required = new ArrayList<>(List.of("LEC"));
    ComponentRequirements rules =
        new ComponentRequirements(true, required, List.of("TUT"), "Published rule");
    required.clear();
    assertEquals(List.of("LEC"), rules.requiredMethods());
    assertEquals(List.of("TUT"), rules.optionalMethods());
    assertFalse(ComponentRequirements.unknown().verified());
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of(), List.of(), "source"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of("LEC"), List.of(), ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of(""), List.of(), "source"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of("LEC"), List.of(""), "source"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of("LEC", "LEC"), List.of(), "source"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of("LEC"), List.of("TUT", "TUT"), "source"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ComponentRequirements(true, List.of("LEC"), List.of("LEC"), "source"));
  }
}
