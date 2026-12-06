package usecase.checkprerequisites;

/** Starts a prerequisite check. */
public interface CheckPrerequisitesInputBoundary {
  /** Checks the selected offering against the supplied academic history. */
  void execute(CheckPrerequisitesRequest request);
}
