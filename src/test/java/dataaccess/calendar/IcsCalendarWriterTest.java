package dataaccess.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import usecase.exportplan.CalendarEvent;
import usecase.exportplan.CalendarExportException;

class IcsCalendarWriterTest {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-04T21:30:00Z"), ZoneOffset.UTC);
  private static final CalendarEvent LECTURE = new CalendarEvent("CSC207H1 LEC0101", "BA 1130",
      "Software Design", LocalDate.of(2026, 9, 14), LocalTime.of(10, 0), LocalTime.of(11, 0),
      LocalDate.of(2026, 12, 7), 1,
      List.of(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 26)));
  private static final CalendarEvent TUTORIAL = new CalendarEvent("CSC207H1 TUT0101", "", "",
      LocalDate.of(2026, 9, 8), LocalTime.of(15, 0), LocalTime.of(16, 0),
      LocalDate.of(2026, 12, 7), 2, List.of());

  @TempDir
  Path folder;

  private final IcsCalendarWriter writer = new IcsCalendarWriter(CLOCK);

  @Test
  void writesRepeatingEventInTorontoTime() throws Exception {
    Path file = folder.resolve("fall.ics");
    writer.write(file.toString(), List.of(LECTURE));
    String text = Files.readString(file, StandardCharsets.UTF_8);

    assertTrue(text.startsWith("BEGIN:VCALENDAR\r\nVERSION:2.0\r\n"));
    assertTrue(text.endsWith("END:VEVENT\r\nEND:VCALENDAR\r\n"));
    assertTrue(text.contains("TZID:America/Toronto\r\n"));
    assertTrue(text.contains("SUMMARY:CSC207H1 LEC0101\r\n"));
    assertTrue(text.contains("DTSTAMP:20261204T213000Z\r\n"));
    assertTrue(text.contains("DTSTART;TZID=America/Toronto:20260914T100000\r\n"));
    assertTrue(text.contains("DTEND;TZID=America/Toronto:20260914T110000\r\n"));
    // Dec 7 at 23:59:59 in Toronto (EST, UTC-5) is Dec 8 at 04:59:59 UTC.
    assertTrue(text.contains("RRULE:FREQ=WEEKLY;INTERVAL=1;UNTIL=20261208T045959Z\r\n"));
    assertTrue(text.contains(
        "EXDATE;TZID=America/Toronto:20261012T100000,20261026T100000\r\n"));
    assertTrue(text.contains("LOCATION:BA 1130\r\n"));
    assertTrue(text.contains("DESCRIPTION:Software Design\r\n"));
    assertTrue(text.contains("UID:20260914T100000-1@csc207-course-planner\r\n"));
  }

  @Test
  void leavesOutEmptyDetailsAndNumbersEachEvent() {
    String text = writer.format(List.of(LECTURE, TUTORIAL));

    assertTrue(text.contains("RRULE:FREQ=WEEKLY;INTERVAL=2;UNTIL=20261208T045959Z\r\n"));
    assertTrue(text.contains("UID:20260908T150000-2@csc207-course-planner\r\n"));
    assertEquals(2, text.split("BEGIN:VEVENT", -1).length - 1);
    assertEquals(1, text.split("LOCATION:", -1).length - 1);
    assertEquals(1, text.split("EXDATE", -1).length - 1);
  }

  @Test
  void emptyListStillMakesValidCalendar() {
    String text = writer.format(List.of());

    assertTrue(text.contains("END:VTIMEZONE\r\nEND:VCALENDAR\r\n"));
    assertFalse(text.contains("VEVENT"));
  }

  @Test
  void escapesSpecialCharacters() {
    assertEquals("a\\, b\\; c\\\\d\\ne\\nf", IcsCalendarWriter.escape("a, b; c\\d\ne\r\nf"));
  }

  @Test
  void foldsLongLinesAtSeventyFiveBytes() {
    String line = "DESCRIPTION:" + "x".repeat(100);
    String folded = IcsCalendarWriter.fold(line);

    assertEquals(line.substring(0, 75) + "\r\n " + line.substring(75), folded);
    assertEquals("short", IcsCalendarWriter.fold("short"));
    // A two-byte letter is never split in half.
    String accents = "é".repeat(40);
    assertEquals("é".repeat(37) + "\r\n " + "é".repeat(3), IcsCalendarWriter.fold(accents));
  }

  @Test
  void reportsFileThatCannotBeWritten() {
    String missingFolder = folder.resolve("missing").resolve("fall.ics").toString();

    CalendarExportException error = assertThrows(CalendarExportException.class,
        () -> writer.write(missingFolder, List.of(LECTURE)));
    assertEquals("The file could not be written.", error.getMessage());
    assertThrows(CalendarExportException.class, () -> writer.write("bad\0name", List.of()));
    assertThrows(NullPointerException.class, () -> new IcsCalendarWriter(null));
  }
}
