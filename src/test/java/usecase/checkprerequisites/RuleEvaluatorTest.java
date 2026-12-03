package usecase.checkprerequisites;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import usecase.checkprerequisites.ScopedCreditRequirement.EarnedCourse;

class RuleEvaluatorTest {
  @Test
  void conditionalNeedsReviewWhenConditionIsUnknownAndBranchesDisagree() {
    PrerequisiteRule rule = new PrerequisiteRule.Conditional(
        new PrerequisiteRule.Fact("departmentPermission"),
        new PrerequisiteRule.Course("CSC148H1", null),
        new PrerequisiteRule.Course("CSC111H1", null));
    RuleEvaluator.Profile profile = new RuleEvaluator.Profile(
        Set.of("CSC148H1"), Map.of("CSC148H1", BigDecimal.valueOf(75)),
        true, null, Map.of(), Map.of(), null);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void scopedCreditsCountOnlyCoursesInTheRequiredSubject() {
    BigDecimal halfCredit = new BigDecimal("0.5");
    PrerequisiteRule rule =
        new PrerequisiteRule.ScopedCredits(Set.of(), "CSC", 100, null, BigDecimal.ONE);
    RuleEvaluator.Profile profile = new RuleEvaluator.Profile(
        Set.of("CSC148H1", "MAT137Y1"), Map.of(),
        true, null, Map.of(),
        Map.of(
            "CSC148H1", new EarnedCourse("CSC", 100, halfCredit),
            "MAT137Y1", new EarnedCourse("MAT", 100, BigDecimal.ONE)),
        null);

    assertEquals(PrerequisiteEvaluation.NOT_MET, RuleEvaluator.evaluate(rule, profile));
  }
}