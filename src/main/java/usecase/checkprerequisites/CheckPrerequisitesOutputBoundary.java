package usecase.checkprerequisites;

/** Receives the result of a prerequisite check. */
public interface CheckPrerequisitesOutputBoundary {
  /** Presents the completed evaluation to the student. */
  void present(PrerequisiteEvaluation evaluation);
}
