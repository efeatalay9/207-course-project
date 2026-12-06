package interfaceadapter.checkprerequisites;

import usecase.checkprerequisites.CheckPrerequisitesOutputBoundary;
import usecase.checkprerequisites.PrerequisiteEvaluation;

/** Prepares the prerequisite result for display. */
public final class CheckPrerequisitesPresenter implements CheckPrerequisitesOutputBoundary {
  private final CheckPrerequisitesViewModel viewModel;

  /** Writes each evaluation to the prerequisite display model. */
  public CheckPrerequisitesPresenter(CheckPrerequisitesViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void present(PrerequisiteEvaluation evaluation) {
    String status = evaluation.status();
    String statusText = "Needs review";

    if (PrerequisiteEvaluation.MET.equals(status)) {
      statusText = "Prerequisites met";
    } else if (PrerequisiteEvaluation.NOT_MET.equals(status)) {
      statusText = "Requirement missing";
    } else if (PrerequisiteEvaluation.NO_PREREQUISITE_LISTED.equals(status)) {
      statusText = "No prerequisite listed";
    }

    viewModel.update(statusText, evaluation.publishedRequirement(), evaluation.explanation());
  }
}
