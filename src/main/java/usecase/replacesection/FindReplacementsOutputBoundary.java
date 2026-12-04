package usecase.replacesection;

/** Receives the outcome of a search for replacement sections. */
public interface FindReplacementsOutputBoundary {
  /**
   * Called with the replacement options, best first.
   *
   * @param response the options
   */
  void presentOptions(FindReplacementsResponse response);

  /**
   * Called when the requested section is not in the timetable.
   *
   * @param sectionName the requested section, possibly empty
   */
  void presentNotSelected(String sectionName);

  /**
   * Called when the course has no other open section of the same type that is linked to the
   * student's other sections in that course.
   *
   * @param courseCode the course code, or empty if the offering is no longer in the catalogue
   * @param sectionName the section that filled up
   */
  void presentNoAlternatives(String courseCode, String sectionName);

  /**
   * Called when the catalogue could not be read.
   *
   * @param message a short explanation for the student
   */
  void presentFailure(String message);
}
