package dataaccess.calendar;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import usecase.exportplan.TermDates;
import usecase.exportplan.TermDatesLookup;

/**
 * University of Toronto class dates for each catalogue session code.
 *
 * <p>Session codes end in 9 for fall and 1 for winter, for example "20269" is Fall 2026 and
 * "20271" is Winter 2027. Known terms use the published first and last days of classes, reading
 * weeks, and holidays. Other fall and winter terms use typical dates, so an export still works
 * for a new catalogue. Summer terms vary too much to guess, so they are left out.
 */
public final class TorontoTermDates implements TermDatesLookup {
  private static final Map<String, TermDates> KNOWN = Map.of(
      "20269", term(LocalDate.of(2026, 9, 8), LocalDate.of(2026, 12, 7),
          List.of(LocalDate.of(2026, 10, 12)), LocalDate.of(2026, 10, 26)),
      "20271", term(LocalDate.of(2027, 1, 11), LocalDate.of(2027, 4, 9),
          List.of(LocalDate.of(2027, 3, 26)), LocalDate.of(2027, 2, 15)),
      "20279", term(LocalDate.of(2027, 9, 7), LocalDate.of(2027, 12, 6),
          List.of(LocalDate.of(2027, 10, 11)), LocalDate.of(2027, 10, 25)),
      "20281", term(LocalDate.of(2028, 1, 10), LocalDate.of(2028, 4, 7),
          List.of(), LocalDate.of(2028, 2, 21)));

  @Override
  public Optional<TermDates> forSession(String sessionCode) {
    if (sessionCode == null || !sessionCode.matches("\\d{5}")) {
      return Optional.empty();
    }
    if (KNOWN.containsKey(sessionCode)) {
      return Optional.of(KNOWN.get(sessionCode));
    }
    int year = Integer.parseInt(sessionCode.substring(0, 4));
    return switch (sessionCode.charAt(4)) {
      case '9' -> Optional.of(new TermDates(LocalDate.of(year, Month.SEPTEMBER, 8),
          LocalDate.of(year, Month.DECEMBER, 7), List.of()));
      case '1' -> Optional.of(new TermDates(LocalDate.of(year, Month.JANUARY, 10),
          LocalDate.of(year, Month.APRIL, 9), List.of()));
      default -> Optional.empty();
    };
  }

  // Adds the five weekdays of reading week to the holidays.
  private static TermDates term(LocalDate first, LocalDate last, List<LocalDate> holidays,
      LocalDate readingWeekMonday) {
    List<LocalDate> daysOff = new ArrayList<>(holidays);
    for (int day = 0; day < 5; day++) {
      daysOff.add(readingWeekMonday.plusDays(day));
    }
    return new TermDates(first, last, daysOff);
  }
}
