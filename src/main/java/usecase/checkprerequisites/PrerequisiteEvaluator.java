package usecase.checkprerequisites;

/** Checks prerequisites for the offering identified in the request. */
public interface PrerequisiteEvaluator {
  /** Checks the request and returns the outcome and published requirement. */
  PrerequisiteEvaluation evaluate(CheckPrerequisitesRequest request);
}
