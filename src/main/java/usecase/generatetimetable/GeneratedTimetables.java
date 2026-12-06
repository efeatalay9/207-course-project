package usecase.generatetimetable;

import domain.SelectedSection;
import java.util.List;

/** A result belongs to the exact basket and active timetable provided to its search. */
public record GeneratedTimetables(
    List<BasketCourse> basket,
    List<SelectedSection> baseline,
    List<TimetableOption> options,
    boolean exhaustive,
    int combinations,
    String message) {
  /** Captures each list before exposing the result to the presenter. */
  public GeneratedTimetables {
    basket = List.copyOf(basket);
    baseline = List.copyOf(baseline);
    options = List.copyOf(options);
  }
}
