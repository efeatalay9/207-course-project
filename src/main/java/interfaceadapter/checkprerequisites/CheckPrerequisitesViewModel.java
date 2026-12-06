package interfaceadapter.checkprerequisites;

/** Holds the text displayed after a prerequisite check. */
public final class CheckPrerequisitesViewModel {
  private String statusText = "";
  private String publishedRequirement = "";
  private String explanation = "";

  /** Replaces all prerequisite display fields together. */
  public void update(String statusText, String publishedRequirement, String explanation) {
    this.statusText = statusText;
    this.publishedRequirement = publishedRequirement;
    this.explanation = explanation;
  }

  /** Returns the result label for the student. */
  public String statusText() {
    return statusText;
  }

  /** Returns the published prerequisite text. */
  public String publishedRequirement() {
    return publishedRequirement;
  }

  /** Returns the explanation shown with the result. */
  public String explanation() {
    return explanation;
  }
}
