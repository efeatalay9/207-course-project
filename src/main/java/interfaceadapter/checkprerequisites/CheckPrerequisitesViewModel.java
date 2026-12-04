package interfaceadapter.checkprerequisites;

/** Holds the text displayed after a prerequisite check. */
public final class CheckPrerequisitesViewModel {
  private String statusText = "";
  private String publishedRequirement = "";
  private String explanation = "";

  public void update(String statusText, String publishedRequirement, String explanation) {
    this.statusText = statusText;
    this.publishedRequirement = publishedRequirement;
    this.explanation = explanation;
  }

  public String statusText() {
    return statusText;
  }

  public String publishedRequirement() {
    return publishedRequirement;
  }

  public String explanation() {
    return explanation;
  }
}