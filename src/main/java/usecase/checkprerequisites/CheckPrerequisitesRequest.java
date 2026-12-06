package usecase.checkprerequisites;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Holds the offering and course history for a prerequisite check. */
public class CheckPrerequisitesRequest {
  public final String offeringId;
  public final String courseCode;
  public final Set<String> completedCourses;
  public final Map<String, Double> grades;
  public final boolean completeHistory;
  public final boolean bundledSnapshot;
  public final Optional<String> prerequisiteText;
  public final List<String> prerequisiteNotes;

  /** Builds a request against the bundled prerequisite snapshot. */
  public CheckPrerequisitesRequest(
      String offeringId,
      String courseCode,
      Set<String> completedCourses,
      Map<String, Double> grades,
      boolean completeHistory) {
    this(
        offeringId,
        courseCode,
        completedCourses,
        grades,
        completeHistory,
        true,
        Optional.empty(),
        List.of());
  }

  /** Includes source text and notes to check against the archived rule. */
  public CheckPrerequisitesRequest(
      String offeringId,
      String courseCode,
      Set<String> completedCourses,
      Map<String, Double> grades,
      boolean completeHistory,
      boolean bundledSnapshot,
      Optional<String> prerequisiteText,
      List<String> prerequisiteNotes) {
    this.offeringId = offeringId;
    this.courseCode = courseCode;
    this.completedCourses = Set.copyOf(completedCourses);
    this.grades = Map.copyOf(grades);
    this.completeHistory = completeHistory;
    this.bundledSnapshot = bundledSnapshot;
    this.prerequisiteText = prerequisiteText;
    this.prerequisiteNotes = List.copyOf(prerequisiteNotes);
  }
}
