package interfaceadapter.checkprerequisites;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Optional;
import usecase.checkprerequisites.CheckPrerequisitesInputBoundary;
import usecase.checkprerequisites.CheckPrerequisitesRequest;

/** Passes the selected offering and course history to the prerequisite use case. */
public final class CheckPrerequisitesController {
  private final CheckPrerequisitesInputBoundary useCase;

  public CheckPrerequisitesController(CheckPrerequisitesInputBoundary useCase) {
    this.useCase = useCase;
  }

  public void check(
      String offeringId, String courseCode, Set<String> completedCourses,
      Map<String, Double> grades, boolean completeHistory,
      boolean live, Optional<String> prerequisiteText, List<String> prerequisiteNotes) {
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        offeringId, courseCode, completedCourses, grades, completeHistory,
        live, prerequisiteText, prerequisiteNotes);
    useCase.execute(request);
  }
}