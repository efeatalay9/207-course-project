package interfaceadapter.checkprerequisites;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import usecase.checkprerequisites.PrerequisiteEvaluation;

class CheckPrerequisitesPresenterTest {
  @Test
  void showsNeedsReviewWithPublishedRequirementAndExplanation() {
    CheckPrerequisitesViewModel viewModel = new CheckPrerequisitesViewModel();
    CheckPrerequisitesPresenter presenter = new CheckPrerequisitesPresenter(viewModel);

    String requirement = "Minimum 60% in CSC148H1 or an accepted alternative.";
    String explanation = "The grade for CSC148H1 is missing.";

    presenter.present(new PrerequisiteEvaluation(
        PrerequisiteEvaluation.NEEDS_REVIEW, requirement, explanation));

    assertEquals("Needs review", viewModel.statusText());
    assertEquals(requirement, viewModel.publishedRequirement());
    assertEquals(explanation, viewModel.explanation());
  }
}