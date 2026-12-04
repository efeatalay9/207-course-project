package usecase.checkprerequisites;

import java.util.List;

/** Combines the results of requirements in an AND or OR group. */
public final class RequirementGroup {
  private RequirementGroup() {
  }

  /**
   * Combines the results of the individual requirements.
   */
  public static String evaluate(
      List<String> results, String decisive, String fallback) {
    String overall = fallback;
    for (String result : results) {
      if (decisive.equals(result)) {
        return decisive;
      }
      if (PrerequisiteEvaluation.NEEDS_REVIEW.equals(result)) {
        overall = PrerequisiteEvaluation.NEEDS_REVIEW;
      }
    }
    return overall;
  }
}