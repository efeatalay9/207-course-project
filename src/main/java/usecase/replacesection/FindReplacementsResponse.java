package usecase.replacesection;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * The sections that could replace a full one, best options first.
 *
 * @param offeringId the offering that owns the full section
 * @param courseCode the course code shown to the student
 * @param fullSection the section that filled up
 * @param options every other section of the same type, ordered with fitting ones first
 */
public record FindReplacementsResponse(
    String offeringId, String courseCode, String fullSection, List<Option> options) {
  /** Copies the options so later changes cannot alter the result. */
  public FindReplacementsResponse {
    Objects.requireNonNull(offeringId, "offeringId");
    Objects.requireNonNull(courseCode, "courseCode");
    Objects.requireNonNull(fullSection, "fullSection");
    options = List.copyOf(options);
  }

  /**
   * One possible replacement section.
   *
   * @param sectionName the section name
   * @param meetings when the section meets
   * @param clashesWith the selected sections it surely overlaps, for example "MAT137Y1 LEC0101"
   * @param mayOverlapWith the selected sections it might overlap, for example when one of them
   *     meets only in alternating weeks
   * @param timesUnknown true when some times are unknown, so a fit cannot be confirmed
   */
  public record Option(
      String sectionName, List<Meeting> meetings, List<String> clashesWith,
      List<String> mayOverlapWith, boolean timesUnknown) {
    /** Copies the lists so later changes cannot alter the option. */
    public Option {
      Objects.requireNonNull(sectionName, "sectionName");
      meetings = List.copyOf(meetings);
      clashesWith = List.copyOf(clashesWith);
      mayOverlapWith = List.copyOf(mayOverlapWith);
    }

    /**
     * Creates an option with no possible overlaps.
     *
     * @param sectionName the section name
     * @param meetings when the section meets
     * @param clashesWith the selected sections it surely overlaps
     * @param timesUnknown true when some times are unknown
     */
    public Option(
        String sectionName, List<Meeting> meetings, List<String> clashesWith,
        boolean timesUnknown) {
      this(sectionName, meetings, clashesWith, List.of(), timesUnknown);
    }

    /**
     * Reports whether the section surely fits around the rest of the timetable.
     *
     * @return true when it has no clashes, no possible overlaps, and all times are known
     */
    public boolean fits() {
      return clashesWith.isEmpty() && mayOverlapWith.isEmpty() && !timesUnknown;
    }

    /**
     * Reports whether a fit is uncertain: no sure clash, but times are unknown or may overlap.
     *
     * @return true when the section might fit but this cannot be confirmed
     */
    public boolean uncertain() {
      return clashesWith.isEmpty() && !fits();
    }
  }

  /**
   * One weekly meeting of an option.
   *
   * @param day the weekday
   * @param start when it starts
   * @param end when it ends
   */
  public record Meeting(DayOfWeek day, LocalTime start, LocalTime end) {}
}
