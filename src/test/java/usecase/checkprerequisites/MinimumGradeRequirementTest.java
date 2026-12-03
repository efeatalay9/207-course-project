package usecase.checkprerequisites;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MinimumGradeRequirementTest {
  private static final String CSC207_OFFERING_ID = "69dd3ea4830c3634bbb69a45";

  @Test
  void meetsRequirementAtExactCutoff() {
    MinimumGradeRequirement requirement =
        new MinimumGradeRequirement("CSC148H1", 60.0);
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        Map.of("CSC148H1", 60.0), true);

    assertEquals(MinimumGradeRequirement.Result.MET, requirement.check(request));
  }

  @Test
  void gradeBelowCutoffDoesNotMeetRequirement() {
    MinimumGradeRequirement requirement =
        new MinimumGradeRequirement("CSC148H1", 60.0);
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        Map.of("CSC148H1", 59.99),
        true);

    assertEquals(MinimumGradeRequirement.Result.NOT_MET, requirement.check(request));
  }

  @Test
  void missingGradeNeedsReview() {
    MinimumGradeRequirement requirement =
        new MinimumGradeRequirement("CSC148H1", 60.0);
    CheckPrerequisitesRequest request = new CheckPrerequisitesRequest(
        CSC207_OFFERING_ID,
        "CSC207H1",
        Set.of("CSC148H1"),
        Map.of(),
        true);

    assertEquals(MinimumGradeRequirement.Result.NEEDS_REVIEW, requirement.check(request));
  }
}