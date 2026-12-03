package usecase.checkprerequisites;

/** Checks prerequisites for the offering identified in the request. */
public interface PrerequisiteEvaluator {
  PrerequisiteEvaluation evaluate(CheckPrerequisitesRequest request);
}