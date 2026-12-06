package usecase.checkprerequisites;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** A prerequisite rule after the catalogue has parsed its source data. */
public interface PrerequisiteRule {
  /** Represents an offering with no published prerequisite. */
  record NoneListed() implements PrerequisiteRule {}

  /** Preserves the reason a rule needs individual review. */
  record NeedsReview(String reason) implements PrerequisiteRule {}

  /** Requires a course and, when supplied, a minimum grade. */
  record Course(String code, BigDecimal minimumGrade) implements PrerequisiteRule {}

  /** Requires a minimum number of earned credits. */
  record Credits(BigDecimal minimum) implements PrerequisiteRule {}

  /** Requires a minimum cumulative GPA. */
  record Gpa(BigDecimal minimum) implements PrerequisiteRule {}

  /** Counts credits only from courses matching the specified codes, subject or level. */
  record ScopedCredits(
      Set<String> eligibleCodes,
      String subject,
      Integer level,
      Integer minimumLevel,
      BigDecimal minimum)
      implements PrerequisiteRule {
    public ScopedCredits {
      eligibleCodes = Set.copyOf(eligibleCodes);
    }
  }

  /** Requires a named fact supplied by the student. */
  record Fact(String key) implements PrerequisiteRule {}

  /** Requires every child rule to hold. */
  record All(List<PrerequisiteRule> rules) implements PrerequisiteRule {
    public All {
      rules = List.copyOf(rules);
    }
  }

  /** Requires at least one child rule to hold. */
  record Any(List<PrerequisiteRule> rules) implements PrerequisiteRule {
    public Any {
      rules = List.copyOf(rules);
    }
  }

  /** Selects a requirement using the result of a condition. */
  record Conditional(
      PrerequisiteRule condition, PrerequisiteRule whenTrue, PrerequisiteRule whenFalse)
      implements PrerequisiteRule {}
}
