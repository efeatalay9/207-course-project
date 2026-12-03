package usecase.checkprerequisites;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import usecase.checkprerequisites.ScopedCreditRequirement.EarnedCourse;

/** Evaluates a parsed prerequisite rule against a student's course history. */
public final class RuleEvaluator {
  private RuleEvaluator() {}

  /** Student information used while checking a rule. */
  public record Profile(
      Set<String> completed,
      Map<String, BigDecimal> grades,
      boolean historyComplete,
      BigDecimal earnedCredits,
      Map<String, Boolean> confirmedFacts,
      Map<String, EarnedCourse> earnedCourses,
      BigDecimal cumulativeGpa) {}

  /** Returns the status of a parsed prerequisite rule. */
  public static String evaluate(PrerequisiteRule rule, Profile profile) {
    if (rule instanceof PrerequisiteRule.NoneListed) {
      return PrerequisiteEvaluation.NO_PREREQUISITE_LISTED;
    }
    if (rule instanceof PrerequisiteRule.NeedsReview) {
      return PrerequisiteEvaluation.NEEDS_REVIEW;
    }
    if (rule instanceof PrerequisiteRule.Course course) {
      return CourseRequirement.evaluate(
          profile.completed().contains(course.code()),
          profile.historyComplete(),
          profile.grades().get(course.code()),
          course.minimumGrade());
    }
    if (rule instanceof PrerequisiteRule.Credits credits) {
      return MinimumValueRequirement.evaluate(profile.earnedCredits(), credits.minimum());
    }
    if (rule instanceof PrerequisiteRule.Gpa gpa) {
      return MinimumValueRequirement.evaluate(profile.cumulativeGpa(), gpa.minimum());
    }
    if (rule instanceof PrerequisiteRule.ScopedCredits credits) {
      return ScopedCreditRequirement.evaluate(
          profile.completed(), profile.earnedCourses(), profile.historyComplete(),
          credits.eligibleCodes(), credits.subject(), credits.level(),
          credits.minimumLevel(), credits.minimum());
    }
    if (rule instanceof PrerequisiteRule.Fact fact) {
      Boolean confirmed = profile.confirmedFacts().get(fact.key());
      if (confirmed == null) {
        return PrerequisiteEvaluation.NEEDS_REVIEW;
      }
      return confirmed ? PrerequisiteEvaluation.MET : PrerequisiteEvaluation.NOT_MET;
    }
    if (rule instanceof PrerequisiteRule.All all) {
      return evaluateGroup(
          all.rules(), profile, PrerequisiteEvaluation.NOT_MET, PrerequisiteEvaluation.MET);
    }
    if (rule instanceof PrerequisiteRule.Any any) {
      return evaluateGroup(
          any.rules(), profile, PrerequisiteEvaluation.MET, PrerequisiteEvaluation.NOT_MET);
    }
    if (rule instanceof PrerequisiteRule.Conditional conditional) {
      return evaluateConditional(conditional, profile);
    }
    throw new IllegalArgumentException("Unsupported prerequisite rule");
  }

  /** Evaluates a looked-up rule and includes its published evidence in the result. */
  public static PrerequisiteEvaluation evaluateMatch(
      PrerequisiteRuleLookup.Match match, Profile profile) {
    String status = evaluate(match.rule(), profile);
    String explanation = switch (status) {
      case PrerequisiteEvaluation.MET -> "Listed prerequisites met based on the supplied profile";
      case PrerequisiteEvaluation.NOT_MET ->
          "Listed prerequisites not met based on the supplied profile";
      case PrerequisiteEvaluation.NO_PREREQUISITE_LISTED ->
          "No prerequisite listed in the source field";
      default -> match.rule() instanceof PrerequisiteRule.NeedsReview review
          ? review.reason()
          : "Check the published requirements and any missing grades, credits, "
          + "cumulative GPA, or confirmations";
    };

    String evidence = match.publishedText();
    if (!match.notes().isEmpty()) {
      evidence += "\n\nCatalogue notes:\n" + String.join("\n", match.notes());
    }

    return new PrerequisiteEvaluation(status, evidence, explanation);
  }

  private static String evaluateGroup(
      List<PrerequisiteRule> rules, Profile profile, String decisive, String fallback) {
    List<String> results = new ArrayList<>();
    for (PrerequisiteRule rule : rules) {
      String result = evaluate(rule, profile);
      if (decisive.equals(result)) {
        return decisive;
      }
      results.add(result);
    }
    return RequirementGroup.evaluate(results, decisive, fallback);
  }

  private static String evaluateConditional(
      PrerequisiteRule.Conditional rule, Profile profile) {
    String condition = evaluate(rule.condition(), profile);
    if (PrerequisiteEvaluation.MET.equals(condition)) {
      return evaluate(rule.whenTrue(), profile);
    }
    if (PrerequisiteEvaluation.NOT_MET.equals(condition)) {
      return evaluate(rule.whenFalse(), profile);
    }

    String whenTrue = evaluate(rule.whenTrue(), profile);
    String whenFalse = evaluate(rule.whenFalse(), profile);
    return whenTrue.equals(whenFalse) ? whenTrue : PrerequisiteEvaluation.NEEDS_REVIEW;
  }
}