package usecase.checkprerequisites;
import dataaccess.prerequisites.ArchivedPrerequisiteEvaluator;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CheckPrerequisitesInteractorTest {
  private static final String CSC207_OFFERING_ID = "69dd3ea4830c3634bbb69a45";

  @Test
  void passesRequestToEvaluatorAndSendsResultToPresenter() {
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        Map.of("CSC148H1", 60.0),
        true);
    PrerequisiteEvaluation expected = new PrerequisiteEvaluation(
        PrerequisiteEvaluation.MET,
        "Minimum 60% in an accepted course",
        "CSC148H1 meets the grade cutoff.");
    List<PrerequisiteEvaluation> results = new ArrayList<>();

    PrerequisiteEvaluator evaluator = new PrerequisiteEvaluator() {
      @Override
      public PrerequisiteEvaluation evaluate(CheckPrerequisitesRequest input) {
        assertSame(request, input);
        return expected;
      }
    };

    CheckPrerequisitesOutputBoundary presenter = new CheckPrerequisitesOutputBoundary() {
      @Override
      public void present(PrerequisiteEvaluation evaluation) {
        results.add(evaluation);
      }
    };

    CheckPrerequisitesInteractor interactor =
        new CheckPrerequisitesInteractor(evaluator, presenter);

    interactor.execute(request);

    assertEquals(1, results.size());
    assertSame(expected, results.get(0));
  }

  @Test
  void archivedRuleAcceptsExactlySixtyPercent() throws IOException {
    PrerequisiteEvaluation result = checkArchivedCsc207(Map.of("CSC148H1", 60.0));

    assertEquals(PrerequisiteEvaluation.MET, result.status());
    assertFalse(result.publishedRequirement().isBlank());
  }

  @Test
  void archivedRuleRejectsGradeBelowCutoff() throws IOException {
    PrerequisiteEvaluation result = checkArchivedCsc207(Map.of("CSC148H1", 59.99));

    assertEquals(PrerequisiteEvaluation.NOT_MET, result.status());
  }

  @Test
  void archivedRuleNeedsReviewWhenGradeIsMissing() throws IOException {
    PrerequisiteEvaluation result = checkArchivedCsc207(Map.of());

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, result.status());
  }

  private PrerequisiteEvaluation checkArchivedCsc207(Map<String, Double> grades)
      throws IOException {
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        grades,
        true);
    List<PrerequisiteEvaluation> results = new ArrayList<>();

    CheckPrerequisitesOutputBoundary output = new CheckPrerequisitesOutputBoundary() {
      @Override
      public void present(PrerequisiteEvaluation evaluation) {
        results.add(evaluation);
      }
    };

    CheckPrerequisitesInteractor interactor = new CheckPrerequisitesInteractor(
        ArchivedPrerequisiteEvaluator.loadBundled(), output);
    interactor.execute(request);

    assertEquals(1, results.size());
    return results.get(0);
  }

  @Test
  void changedLiveRequirementNeedsReviewAndShowsCurrentWording() throws IOException {
    String currentWording = "At least 70% in CSC148H1";

    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        Map.of("CSC148H1", 60.0),
        true,  // The student's course history is complete.
        true,  // Treat the supplied wording as live catalogue data.
        Optional.of(currentWording),
        List.of());

    PrerequisiteEvaluation result =
        ArchivedPrerequisiteEvaluator.loadBundled().evaluate(request);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, result.status());
    assertEquals(currentWording, result.publishedRequirement());
  }

  @Test
  void matchingLiveRequirementUsesArchivedRule() throws IOException {
    ArchivedPrerequisiteEvaluator evaluator =
        ArchivedPrerequisiteEvaluator.loadBundled();

    CheckPrerequisitesRequest offlineRequest = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID, "CSC207H1",
        Set.of("CSC148H1"), Map.of("CSC148H1", 60.0), true);
    PrerequisiteEvaluation archived = evaluator.evaluate(offlineRequest);

    CheckPrerequisitesRequest liveRequest = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID, "CSC207H1",
        Set.of("CSC148H1"), Map.of("CSC148H1", 60.0), true,
        true, Optional.of("<p>" + archived.publishedRequirement() + "</p>"),
        List.of("<p><strong>Timetable Instructions</strong></p>"
        + "<p>Students enrolled in LEC0101 must enrol in TUT0201</p>"));

    assertEquals(PrerequisiteEvaluation.MET, evaluator.evaluate(liveRequest).status());
  }

}