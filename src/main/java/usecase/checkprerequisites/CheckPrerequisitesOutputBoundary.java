package usecase.checkprerequisites;

/** Receives the result of a prerequisite check. */
public interface CheckPrerequisitesOutputBoundary {
  void present(PrerequisiteEvaluation evaluation);
}