package usecase.checkprerequisites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import usecase.checkprerequisites.ScopedCreditRequirement.EarnedCourse;

class RuleEvaluatorTest {
  @Test
  void conditionalNeedsReviewWhenConditionIsUnknownAndBranchesDisagree() {
    PrerequisiteRule rule =
        new PrerequisiteRule.Conditional(
            new PrerequisiteRule.Fact("departmentPermission"),
            new PrerequisiteRule.Course("CSC148H1", null),
            new PrerequisiteRule.Course("CSC111H1", null));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of("CSC148H1"),
            Map.of("CSC148H1", BigDecimal.valueOf(75)),
            true,
            null,
            Map.of(),
            Map.of(),
            null);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void scopedCreditsCountOnlyCoursesInTheRequiredSubject() {
    BigDecimal halfCredit = new BigDecimal("0.5");
    PrerequisiteRule rule =
        new PrerequisiteRule.ScopedCredits(Set.of(), "CSC", 100, null, BigDecimal.ONE);
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of("CSC148H1", "MAT137Y1"),
            Map.of(),
            true,
            null,
            Map.of(),
            Map.of(
                "CSC148H1", new EarnedCourse("CSC", 100, halfCredit),
                "MAT137Y1", new EarnedCourse("MAT", 100, BigDecimal.ONE)),
            null);

    assertEquals(PrerequisiteEvaluation.NOT_MET, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void totalCreditsAtExactlyTheMinimumMeetTheRequirement() {
    PrerequisiteRule rule = new PrerequisiteRule.Credits(BigDecimal.valueOf(4));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of(), Map.of(), true, BigDecimal.valueOf(4), Map.of(), Map.of(), null);

    assertEquals(PrerequisiteEvaluation.MET, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void gpaBelowTheMinimumDoesNotMeetTheRequirement() {
    PrerequisiteRule rule = new PrerequisiteRule.Gpa(BigDecimal.valueOf(3));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of(), Map.of(), true, null, Map.of(), Map.of(), new BigDecimal("2.9"));

    assertEquals(PrerequisiteEvaluation.NOT_MET, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void missingGpaNeedsReview() {
    PrerequisiteRule rule = new PrerequisiteRule.Gpa(BigDecimal.valueOf(3));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(Set.of(), Map.of(), true, null, Map.of(), Map.of(), null);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void offeringWithNoPrerequisiteShowsNoPrerequisiteListed() {
    PrerequisiteRuleLookup.Match match =
        new PrerequisiteRuleLookup.Match(new PrerequisiteRule.NoneListed(), "", List.of());
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(Set.of(), Map.of(), true, null, Map.of(), Map.of(), null);

    PrerequisiteEvaluation result = RuleEvaluator.evaluateMatch(match, profile);

    assertEquals(PrerequisiteEvaluation.NO_PREREQUISITE_LISTED, result.status());
    assertEquals("No prerequisite listed in the source field", result.explanation());
  }

  @Test
  void conditionalUsesTheBranchSelectedByConfirmedPermission() {
    PrerequisiteRule rule =
        new PrerequisiteRule.Conditional(
            new PrerequisiteRule.Fact("departmentPermission"),
            new PrerequisiteRule.Course("CSC148H1", null),
            new PrerequisiteRule.Course("CSC111H1", null));

    Set<String> completed = Set.of("CSC148H1");
    Map<String, BigDecimal> grades = Map.of("CSC148H1", BigDecimal.valueOf(75));

    RuleEvaluator.Profile permissionGranted =
        new RuleEvaluator.Profile(
            completed, grades, true, null, Map.of("departmentPermission", true), Map.of(), null);
    RuleEvaluator.Profile permissionDenied =
        new RuleEvaluator.Profile(
            completed, grades, true, null, Map.of("departmentPermission", false), Map.of(), null);

    assertEquals(PrerequisiteEvaluation.MET, RuleEvaluator.evaluate(rule, permissionGranted));
    assertEquals(PrerequisiteEvaluation.NOT_MET, RuleEvaluator.evaluate(rule, permissionDenied));
  }

  @Test
  void scopedCreditsMeetMinimumWhenAnEligibleCourseHasEnoughCredit() {
    PrerequisiteRule rule =
        new PrerequisiteRule.ScopedCredits(
            Set.of("CSC148H1"), "CSC", null, 100, new BigDecimal("0.5"));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of("CSC148H1", "MAT137Y1"),
            Map.of(),
            true,
            null,
            Map.of(),
            Map.of("CSC148H1", new EarnedCourse("CSC", 100, new BigDecimal("0.5"))),
            null);

    assertEquals(PrerequisiteEvaluation.MET, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void scopedCreditsNeedReviewWhenCourseDetailsAreMissing() {
    PrerequisiteRule rule =
        new PrerequisiteRule.ScopedCredits(Set.of(), "CSC", 100, null, BigDecimal.ONE);
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of("CSC108H1", "CSC148H1", "CSC111H1"),
            Map.of(),
            true,
            null,
            Map.of(),
            Map.of(
                "CSC108H1", new EarnedCourse(null, 100, new BigDecimal("0.5")),
                "CSC148H1", new EarnedCourse("CSC", null, new BigDecimal("0.5"))),
            null);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void earnedCourseRejectsInvalidSubject() {
    assertThrows(IllegalArgumentException.class, () -> new EarnedCourse("CS", 100, BigDecimal.ONE));
  }

  @Test
  void earnedCourseRejectsInvalidLevel() {
    assertThrows(
        IllegalArgumentException.class, () -> new EarnedCourse("CSC", 150, BigDecimal.ONE));
  }

  @Test
  void earnedCourseRejectsNegativeCredit() {
    assertThrows(
        IllegalArgumentException.class, () -> new EarnedCourse("CSC", 100, new BigDecimal("-0.5")));
  }

  @Test
  void allRequiredCoursesAreNotMetWhenOneGradeIsTooLow() {
    PrerequisiteRule rule =
        new PrerequisiteRule.All(
            List.of(
                new PrerequisiteRule.Course("CSC148H1", null),
                new PrerequisiteRule.Course("CSC111H1", null)));
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            Set.of("CSC148H1", "CSC111H1"),
            Map.of("CSC148H1", BigDecimal.valueOf(75), "CSC111H1", BigDecimal.valueOf(49)),
            true,
            null,
            Map.of(),
            Map.of(),
            null);

    assertEquals(PrerequisiteEvaluation.NOT_MET, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void unlistedCourseNeedsReviewWhenHistoryIsIncomplete() {
    PrerequisiteRule rule = new PrerequisiteRule.Course("CSC148H1", null);
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(Set.of(), Map.of(), false, null, Map.of(), Map.of(), null);

    assertEquals(PrerequisiteEvaluation.NEEDS_REVIEW, RuleEvaluator.evaluate(rule, profile));
  }

  @Test
  void unsupportedRuleIsRejected() {
    PrerequisiteRule unsupportedRule = new PrerequisiteRule() {};
    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(Set.of(), Map.of(), true, null, Map.of(), Map.of(), null);

    assertThrows(
        IllegalArgumentException.class, () -> RuleEvaluator.evaluate(unsupportedRule, profile));
  }
}
