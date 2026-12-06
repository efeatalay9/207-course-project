package usecase.checkprerequisites;

/** Holds the result of checking an offering's prerequisites. */
public final class PrerequisiteEvaluation {
  public static final String MET = "MET";
  public static final String NOT_MET = "NOT_MET";
  public static final String NEEDS_REVIEW = "NEEDS_REVIEW";
  public static final String NO_PREREQUISITE_LISTED = "NO_PREREQUISITE_LISTED";

  private final String status;
  private final String publishedRequirement;
  private final String explanation;

  /** Records the outcome alongside the published wording and its explanation. */
  public PrerequisiteEvaluation(String status, String publishedRequirement, String explanation) {
    this.status = status;
    this.publishedRequirement = publishedRequirement;
    this.explanation = explanation;
  }

  /** Returns the prerequisite outcome. */
  public String status() {
    return status;
  }

  /** Returns the published prerequisite wording. */
  public String publishedRequirement() {
    return publishedRequirement;
  }

  /** Returns the reason for the outcome. */
  public String explanation() {
    return explanation;
  }
}
