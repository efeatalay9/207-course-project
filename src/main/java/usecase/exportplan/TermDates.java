package usecase.exportplan;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * When classes run in one term.
 *
 * @param firstDay the first day of classes
 * @param lastDay the last day of classes
 * @param noClassDays days with no classes, such as reading week and holidays
 */
public record TermDates(LocalDate firstDay, LocalDate lastDay, List<LocalDate> noClassDays) {
  /** Checks the order of the dates and takes a read-only copy of the days off. */
  public TermDates {
    Objects.requireNonNull(firstDay, "firstDay");
    Objects.requireNonNull(lastDay, "lastDay");
    if (lastDay.isBefore(firstDay)) {
      throw new IllegalArgumentException("A term must end after it starts.");
    }
    noClassDays = List.copyOf(noClassDays);
  }
}
