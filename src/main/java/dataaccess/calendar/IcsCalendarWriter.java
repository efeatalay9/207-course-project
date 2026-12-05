package dataaccess.calendar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import usecase.exportplan.CalendarEvent;
import usecase.exportplan.CalendarExportException;
import usecase.exportplan.CalendarWriter;

/**
 * Writes class times as an iCalendar (.ics) file that Google Calendar, Apple Calendar, and
 * Outlook can import.
 *
 * <p>Times are written in Toronto time, so classes stay at the right hour across the daylight
 * saving change. Each class becomes one weekly repeating event with its days off excluded.
 */
public final class IcsCalendarWriter implements CalendarWriter {
  private static final String ZONE_ID = "America/Toronto";
  private static final ZoneId ZONE = ZoneId.of(ZONE_ID);
  private static final String NEWLINE = "\r\n";
  private static final int MAX_LINE_BYTES = 75;
  private static final DateTimeFormatter LOCAL =
      DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
  private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
  // Toronto's daylight saving rules, so calendars do not need to look the zone up.
  private static final List<String> TIME_ZONE = List.of(
      "BEGIN:VTIMEZONE",
      "TZID:" + ZONE_ID,
      "BEGIN:DAYLIGHT",
      "TZOFFSETFROM:-0500",
      "TZOFFSETTO:-0400",
      "TZNAME:EDT",
      "DTSTART:19700308T020000",
      "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=2SU",
      "END:DAYLIGHT",
      "BEGIN:STANDARD",
      "TZOFFSETFROM:-0400",
      "TZOFFSETTO:-0500",
      "TZNAME:EST",
      "DTSTART:19701101T020000",
      "RRULE:FREQ=YEARLY;BYMONTH=11;BYDAY=1SU",
      "END:STANDARD",
      "END:VTIMEZONE");

  private final Clock clock;

  /**
   * Creates the writer.
   *
   * @param clock supplies the time stamp written on each event
   */
  public IcsCalendarWriter(Clock clock) {
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public void write(String location, List<CalendarEvent> events) throws CalendarExportException {
    try {
      Files.writeString(Path.of(location), format(events), StandardCharsets.UTF_8);
    } catch (IOException | InvalidPathException exception) {
      throw new CalendarExportException("The file could not be written.");
    }
  }

  /**
   * Builds the text of the calendar file.
   *
   * @param events the class times to include
   * @return the iCalendar text, with CRLF line endings as the standard requires
   */
  public String format(List<CalendarEvent> events) {
    List<String> lines = new ArrayList<>(List.of(
        "BEGIN:VCALENDAR",
        "VERSION:2.0",
        "PRODID:-//CSC207 Course Planner//Export to Calendar//EN",
        "CALSCALE:GREGORIAN",
        "METHOD:PUBLISH",
        "X-WR-CALNAME:My Timetable",
        "X-WR-TIMEZONE:" + ZONE_ID));
    lines.addAll(TIME_ZONE);
    String stamp = UTC.format(LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
    for (int i = 0; i < events.size(); i++) {
      lines.addAll(event(events.get(i), i + 1, stamp));
    }
    lines.add("END:VCALENDAR");

    StringBuilder text = new StringBuilder();
    for (String line : lines) {
      text.append(fold(line)).append(NEWLINE);
    }
    return text.toString();
  }

  private static List<String> event(CalendarEvent event, int number, String stamp) {
    List<String> lines = new ArrayList<>();
    lines.add("BEGIN:VEVENT");
    lines.add("UID:" + LOCAL.format(event.firstDate().atTime(event.start())) + "-" + number
        + "@csc207-course-planner");
    lines.add("DTSTAMP:" + stamp);
    lines.add("SUMMARY:" + escape(event.title()));
    lines.add("DTSTART;TZID=" + ZONE_ID + ":" + local(event.firstDate(), event.start()));
    lines.add("DTEND;TZID=" + ZONE_ID + ":" + local(event.firstDate(), event.end()));
    // UNTIL must be in UTC when the start has a time zone; use the end of the last day.
    String until = UTC.format(event.lastDate().atTime(LocalTime.MAX).atZone(ZONE)
        .withZoneSameInstant(ZoneOffset.UTC));
    lines.add("RRULE:FREQ=WEEKLY;INTERVAL=" + event.weekInterval() + ";UNTIL=" + until);
    if (!event.skippedDates().isEmpty()) {
      List<String> dates = new ArrayList<>();
      for (LocalDate date : event.skippedDates()) {
        dates.add(local(date, event.start()));
      }
      lines.add("EXDATE;TZID=" + ZONE_ID + ":" + String.join(",", dates));
    }
    if (!event.location().isBlank()) {
      lines.add("LOCATION:" + escape(event.location()));
    }
    if (!event.description().isBlank()) {
      lines.add("DESCRIPTION:" + escape(event.description()));
    }
    lines.add("END:VEVENT");
    return lines;
  }

  private static String local(LocalDate date, LocalTime time) {
    return LOCAL.format(date.atTime(time));
  }

  // Backslashes, commas, semicolons, and line breaks have special meaning in iCalendar text.
  static String escape(String text) {
    return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
        .replace("\r\n", "\\n").replace("\n", "\\n");
  }

  // Lines longer than 75 bytes are split, and each extra piece starts with a space.
  static String fold(String line) {
    StringBuilder folded = new StringBuilder();
    int bytes = 0;
    for (int i = 0; i < line.length(); i += Character.charCount(line.codePointAt(i))) {
      String character = new String(Character.toChars(line.codePointAt(i)));
      int size = character.getBytes(StandardCharsets.UTF_8).length;
      if (bytes + size > MAX_LINE_BYTES) {
        folded.append(NEWLINE).append(' ');
        bytes = 1;
      }
      folded.append(character);
      bytes += size;
    }
    return folded.toString();
  }
}
