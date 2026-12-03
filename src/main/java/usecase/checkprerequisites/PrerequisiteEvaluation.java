package usecase.checkprerequisites;

/** Holds the result of checking an offering's prerequisites. */
public final class PrerequisiteEvaluation {
  public static final String MET = MinimumGradeRequirement.Result.MET;
  public static final String NOT_MET = MinimumGradeRequirement.Result.NOT_MET;
  public static final String NEEDS_REVIEW = MinimumGradeRequirement.Result.NEEDS_REVIEW;
  public static final String NO_PREREQUISITE_LISTED = "NO_PREREQUISITE_LISTED";

  private final String status;
  private final String publishedRequirement;
  private final String explanation;

  public PrerequisiteEvaluation(
      String status, String publishedRequirement, String explanation) {
    this.status = status;
    this.publishedRequirement = publishedRequirement;
    this.explanation = explanation;
  }

  public String status() {
    return status;
  }

  public String publishedRequirement() {
    return publishedRequirement;
  }

  public String explanation() {
    return explanation;
  }
}