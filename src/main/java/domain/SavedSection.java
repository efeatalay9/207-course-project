package domain;

import java.util.Objects;

/**
 * One section stored in a saved plan, with the details needed to find and name it again.
 *
 * <p>The course code, title, and term are copied from the catalogue when the plan is saved. They
 * are saved details, not live data: they let the app name a section that is no longer in the
 * catalogue, and they are never used to draw meeting times. The catalogue session and division
 * record which live search found the offering, so the app can fetch it again after a restart.
 * Any detail that was unknown when saving is an empty string.
 *
 * @param selection the offering ID and section name that identify the section
 * @param courseCode the course code when saved, for example CSC207H1
 * @param courseTitle the course title when saved
 * @param term the catalogue term label when saved, for example F or Y
 * @param catalogueSession the live catalogue session code used to find the offering
 * @param catalogueDivision the live catalogue division code used to find the offering
 */
public record SavedSection(
    SelectedSection selection,
    String courseCode,
    String courseTitle,
    String term,
    String catalogueSession,
    String catalogueDivision) {

  /** Requires the selection and turns missing details into empty strings. */
  public SavedSection {
    Objects.requireNonNull(selection, "selection");
    courseCode = clean(courseCode);
    courseTitle = clean(courseTitle);
    term = clean(term);
    catalogueSession = clean(catalogueSession);
    catalogueDivision = clean(catalogueDivision);
  }

  /**
   * Wraps a selection whose details are unknown.
   *
   * @param selection the offering ID and section name
   * @return a saved section with only its identity
   */
  public static SavedSection of(SelectedSection selection) {
    return new SavedSection(selection, "", "", "", "", "");
  }

  /**
   * Reports whether the saved course code is known.
   *
   * @return true when a course code was saved
   */
  public boolean hasCourseCode() {
    return !courseCode.isEmpty();
  }

  /**
   * Reports whether the live catalogue session and division are known.
   *
   * @return true when both were saved
   */
  public boolean hasCatalogueScope() {
    return !catalogueSession.isEmpty() && !catalogueDivision.isEmpty();
  }

  /**
   * Names the section for a student, using the saved details when they are known.
   *
   * @return for example "CSC207H1 F TUT0101 (Software Design)", or the offering ID and section
   *     name when nothing else was saved
   */
  public String label() {
    StringBuilder label = new StringBuilder();
    label.append(hasCourseCode() ? courseCode : selection.offeringId());
    if (!term.isEmpty()) {
      label.append(' ').append(term);
    }
    label.append(' ').append(selection.sectionName());
    if (!courseTitle.isEmpty()) {
      label.append(" (").append(courseTitle).append(')');
    }
    return label.toString();
  }

  private static String clean(String value) {
    return value == null ? "" : value.strip();
  }
}
