package interfaceadapter.checkprerequisites;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import usecase.checkprerequisites.CheckPrerequisitesInputBoundary;
import usecase.checkprerequisites.CheckPrerequisitesRequest;

/** Passes the selected offering and course history to the prerequisite use case. */
public final class CheckPrerequisitesController {
  private final CheckPrerequisitesInputBoundary useCase;

  /** Connects the detail view to the prerequisite checker. */
  public CheckPrerequisitesController(CheckPrerequisitesInputBoundary useCase) {
    this.useCase = useCase;
  }

  /** Submits the selected offering and the student’s course history for evaluation. */
  public void check(
      String offeringId,
      String courseCode,
      Set<String> completedCourses,
      Map<String, Double> grades,
      boolean completeHistory,
      boolean bundledSnapshot,
      Optional<String> prerequisiteText,
      List<String> prerequisiteNotes) {
    CheckPrerequisitesRequest request =
        new CheckPrerequisitesRequest(
            offeringId,
            courseCode,
            completedCourses,
            grades,
            completeHistory,
            bundledSnapshot,
            prerequisiteText,
            prerequisiteNotes);
    useCase.execute(request);
  }
}
