package usecase.checkprerequisites;

/** Runs a prerequisite check and sends the result to the presenter. */
public final class CheckPrerequisitesInteractor implements CheckPrerequisitesInputBoundary {
  private final PrerequisiteEvaluator evaluator;
  private final CheckPrerequisitesOutputBoundary presenter;

  /** Connects the prerequisite evaluator to its presenter. */
  public CheckPrerequisitesInteractor(
      PrerequisiteEvaluator evaluator, CheckPrerequisitesOutputBoundary presenter) {
    this.evaluator = evaluator;
    this.presenter = presenter;
  }

  @Override
  public void execute(CheckPrerequisitesRequest request) {
    PrerequisiteEvaluation evaluation = evaluator.evaluate(request);
    presenter.present(evaluation);
  }
}
