package usecase.generatetimetable;

import domain.SelectedSection;
import java.util.List;

/** A result belongs to the exact basket and active timetable provided to its search. */
public record GeneratedTimetables(
    List<BasketCourse> basket,
    List<SelectedSection> baseline,
    List<TimetableOption> options,
    int combinations,
    Outcome outcome,
    List<String> unverifiedCourses) {
  /** Captures each list before exposing the result to the presenter. */
  public GeneratedTimetables {
    basket = List.copyOf(basket);
    baseline = List.copyOf(baseline);
    options = List.copyOf(options);
    unverifiedCourses = List.copyOf(unverifiedCourses);
  }

  /** Returns whether every permitted combination was examined. */
  public boolean exhaustive() {
    return outcome.status() == Status.COMPLETE;
  }

  /** An outcome and the catalogue identifiers needed to explain it. */
  public record Outcome(
      Status status, String courseCode, String sectionName, String teachingMethod) {
    /** Creates an outcome that applies to the request as a whole. */
    public Outcome(Status status) {
      this(status, "", "", "");
    }
  }

  /** Search completion and validation outcomes, independent of their presentation. */
  public enum Status {
    COMPLETE,
    STOPPED,
    EMPTY_BASKET,
    BASKET_OFFERING_MISSING,
    DUPLICATE_COURSE,
    OFFERING_CANCELLED,
    NO_COMMON_SESSION,
    INVALID_COMPONENT_TYPES,
    NO_USABLE_SECTION,
    FIXED_SECTION_MISSING,
    FIXED_SECTION_CANCELLED,
    CATALOGUE_UNAVAILABLE
  }
}
