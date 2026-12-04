package usecase.checkprerequisites;

/** Starts a prerequisite check. */
public interface CheckPrerequisitesInputBoundary {
  void execute(CheckPrerequisitesRequest request);
}