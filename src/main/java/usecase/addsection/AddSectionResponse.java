package usecase.addsection;

/**
 * Describes the result of an Add to Timetable action.
 *
 * @param outcome whether the timetable changed or why the section was not added
 * @param courseCode the course code, or an empty string when the offering could not be identified
 * @param sectionName the section name, or an empty string when no section could be identified
 * @param linkedConflict an already selected section explicitly incompatible with this choice
 */
public record AddSectionResponse(
    Outcome outcome, String courseCode, String sectionName, String linkedConflict) {
  /** Creates an ordinary section result without a link conflict. */
  public AddSectionResponse(Outcome outcome, String courseCode, String sectionName) {
    this(outcome, courseCode, sectionName, "");
  }

  /**
   * Creates a result for a request whose section could not be identified.
   *
   * @param outcome the reason the section was not added
   */
  public AddSectionResponse(Outcome outcome) {
    this(outcome, "", "");
  }

  /** The outcomes presented after an add request. */
  public enum Outcome {
    ADDED,
    ALREADY_SELECTED,
    NO_SELECTION,
    NOT_FOUND,
    CANCELLED,
    INCOMPATIBLE_LINK,
    CATALOGUE_UNAVAILABLE
  }
}
