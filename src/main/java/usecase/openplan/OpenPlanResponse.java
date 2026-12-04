package usecase.openplan;

import domain.SavedSection;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Describes a plan that was opened.
 *
 * @param location where the plan was read from
 * @param sectionCount how many sections are now in the timetable
 * @param savedAt when the plan was originally saved
 * @param missing sections the catalogue no longer has, with their saved details
 * @param unchecked sections that could not be checked because the catalogue was unavailable
 */
public record OpenPlanResponse(String location, int sectionCount, Instant savedAt,
    List<SavedSection> missing, List<SavedSection> unchecked) {
  /** Copies the lists so later changes cannot alter the response. */
  public OpenPlanResponse {
    missing = List.copyOf(Objects.requireNonNull(missing, "missing"));
    unchecked = List.copyOf(Objects.requireNonNull(unchecked, "unchecked"));
  }

  /**
   * Creates a response where every section was found.
   *
   * @param location where the plan was read from
   * @param sectionCount how many sections are now in the timetable
   * @param savedAt when the plan was originally saved
   */
  public OpenPlanResponse(String location, int sectionCount, Instant savedAt) {
    this(location, sectionCount, savedAt, List.of(), List.of());
  }
}
