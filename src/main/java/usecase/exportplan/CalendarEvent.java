package usecase.exportplan;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * One class time that repeats through a term, ready to be written to a calendar file.
 *
 * @param title the event name, for example "CSC207H1 LEC0101"
 * @param location the room, or an empty string when it is unknown
 * @param description extra text, for example the course title
 * @param firstDate the date of the first class
 * @param start the time the class starts each week
 * @param end the time the class ends each week
 * @param lastDate the last date a class can happen
 * @param weekInterval 1 for every week, 2 for every second week
 * @param skippedDates dates with no class, such as reading week and holidays
 */
public record CalendarEvent(String title, String location, String description,
    LocalDate firstDate, LocalTime start, LocalTime end, LocalDate lastDate, int weekInterval,
    List<LocalDate> skippedDates) {
  /** Checks the event makes sense and takes a read-only copy of the skipped dates. */
  public CalendarEvent {
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(location, "location");
    Objects.requireNonNull(description, "description");
    Objects.requireNonNull(firstDate, "firstDate");
    Objects.requireNonNull(start, "start");
    Objects.requireNonNull(end, "end");
    Objects.requireNonNull(lastDate, "lastDate");
    if (lastDate.isBefore(firstDate) || weekInterval < 1) {
      throw new IllegalArgumentException("An event needs a valid date range and interval.");
    }
    skippedDates = List.copyOf(skippedDates);
  }
}
