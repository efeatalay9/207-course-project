package usecase.exportplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExportPlanDataTest {
  private static final LocalDate SEPT_8 = LocalDate.of(2026, 9, 8);
  private static final LocalDate DEC_7 = LocalDate.of(2026, 12, 7);
  private static final LocalTime TEN = LocalTime.of(10, 0);
  private static final LocalTime ELEVEN = LocalTime.of(11, 0);

  private static CalendarEvent event(LocalDate first, LocalDate last, int interval) {
    return new CalendarEvent("CSC207H1 LEC0101", "", "", first, TEN, ELEVEN, last, interval,
        List.of());
  }

  @Test
  void termDatesKeepReadOnlyCopyOfDaysOff() {
    List<LocalDate> daysOff = new ArrayList<>(List.of(SEPT_8));
    TermDates term = new TermDates(SEPT_8, DEC_7, daysOff);
    daysOff.clear();

    assertEquals(List.of(SEPT_8), term.noClassDays());
    assertThrows(UnsupportedOperationException.class, () -> term.noClassDays().add(DEC_7));
  }

  @Test
  void termDatesRejectBadInput() {
    assertThrows(NullPointerException.class, () -> new TermDates(null, DEC_7, List.of()));
    assertThrows(NullPointerException.class, () -> new TermDates(SEPT_8, null, List.of()));
    assertThrows(IllegalArgumentException.class, () -> new TermDates(DEC_7, SEPT_8, List.of()));
  }

  @Test
  void calendarEventAllowsOneDay() {
    assertEquals(SEPT_8, event(SEPT_8, SEPT_8, 1).lastDate());
  }

  @Test
  void calendarEventRejectsBadInput() {
    assertThrows(IllegalArgumentException.class, () -> event(DEC_7, SEPT_8, 1));
    assertThrows(IllegalArgumentException.class, () -> event(SEPT_8, DEC_7, 0));
    assertThrows(NullPointerException.class, () -> new CalendarEvent(null, "", "", SEPT_8, TEN,
        ELEVEN, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", null, "", SEPT_8, TEN,
        ELEVEN, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", "", null, SEPT_8, TEN,
        ELEVEN, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", "", "", null, TEN,
        ELEVEN, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", "", "", SEPT_8, null,
        ELEVEN, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", "", "", SEPT_8, TEN,
        null, DEC_7, 1, List.of()));
    assertThrows(NullPointerException.class, () -> new CalendarEvent("", "", "", SEPT_8, TEN,
        ELEVEN, null, 1, List.of()));
  }

  @Test
  void responseKeepsReadOnlyCopyOfSkippedSections() {
    List<String> skipped = new ArrayList<>(List.of("MAT137Y1 LEC0101"));
    ExportPlanResponse response = new ExportPlanResponse("a.ics", 2, skipped);
    skipped.clear();

    assertEquals(List.of("MAT137Y1 LEC0101"), response.skipped());
    assertEquals("a.ics", response.location());
    assertEquals(2, response.eventCount());
    assertEquals("Disk full.", new CalendarExportException("Disk full.").getMessage());
  }
}
