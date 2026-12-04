package usecase.checkprerequisites;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RequirementGroupTest {
  @Test
  void andNeedsReviewWhenOneRequiredCourseIsUncertain() {
    List<String> results = List.of(
        PrerequisiteEvaluation.MET, PrerequisiteEvaluation.NEEDS_REVIEW);

    assertEquals(
        PrerequisiteEvaluation.NEEDS_REVIEW,
        RequirementGroup.evaluate(
            results, PrerequisiteEvaluation.NOT_MET, PrerequisiteEvaluation.MET));
  }

  @Test
  void orIsMetWhenOneAlternativeIsMet() {
    List<String> results = List.of(
        PrerequisiteEvaluation.NEEDS_REVIEW, PrerequisiteEvaluation.MET);

    assertEquals(
        PrerequisiteEvaluation.MET,
        RequirementGroup.evaluate(
            results, PrerequisiteEvaluation.MET, PrerequisiteEvaluation.NOT_MET));
  }
}