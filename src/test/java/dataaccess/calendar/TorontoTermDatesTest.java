package dataaccess.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.exportplan.TermDates;

class TorontoTermDatesTest {
  private final TorontoTermDates terms = new TorontoTermDates();

  @Test
  void fall2026UsesPublishedDatesWithThanksgivingAndReadingWeekOff() {
    TermDates fall = terms.forSession("20269").orElseThrow();

    assertEquals(LocalDate.of(2026, 9, 8), fall.firstDay());
    assertEquals(LocalDate.of(2026, 12, 7), fall.lastDay());
    assertEquals(List.of(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 26),
        LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 28), LocalDate.of(2026, 10, 29),
        LocalDate.of(2026, 10, 30)), fall.noClassDays());
  }

  @Test
  void otherKnownTermsArePresent() {
    assertEquals(LocalDate.of(2027, 1, 11), terms.forSession("20271").orElseThrow().firstDay());
    assertEquals(LocalDate.of(2027, 9, 7), terms.forSession("20279").orElseThrow().firstDay());
    assertEquals(LocalDate.of(2028, 4, 7), terms.forSession("20281").orElseThrow().lastDay());
  }

  @Test
  void unknownFallAndWinterTermsUseTypicalDates() {
    TermDates fall = terms.forSession("20299").orElseThrow();
    TermDates winter = terms.forSession("20301").orElseThrow();

    assertEquals(LocalDate.of(2029, 9, 8), fall.firstDay());
    assertEquals(LocalDate.of(2029, 12, 7), fall.lastDay());
    assertEquals(LocalDate.of(2030, 1, 10), winter.firstDay());
    assertEquals(LocalDate.of(2030, 4, 9), winter.lastDay());
    assertTrue(fall.noClassDays().isEmpty());
  }

  @Test
  void summerAndBadCodesAreUnknown() {
    assertEquals(Optional.empty(), terms.forSession("20275"));
    assertEquals(Optional.empty(), terms.forSession("fall"));
    assertEquals(Optional.empty(), terms.forSession(""));
    assertEquals(Optional.empty(), terms.forSession(null));
  }
}
