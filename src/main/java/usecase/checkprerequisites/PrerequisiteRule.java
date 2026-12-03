package usecase.checkprerequisites;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** A prerequisite rule after the catalogue has parsed its source data. */
public interface PrerequisiteRule {
  record NoneListed() implements PrerequisiteRule {}

  record NeedsReview(String reason) implements PrerequisiteRule {}

  record Course(String code, BigDecimal minimumGrade) implements PrerequisiteRule {}

  record Credits(BigDecimal minimum) implements PrerequisiteRule {}

  record Gpa(BigDecimal minimum) implements PrerequisiteRule {}

  record ScopedCredits(
      Set<String> eligibleCodes,
      String subject,
      Integer level,
      Integer minimumLevel,
      BigDecimal minimum) implements PrerequisiteRule {
    public ScopedCredits {
      eligibleCodes = Set.copyOf(eligibleCodes);
    }
  }

  record Fact(String key) implements PrerequisiteRule {}

  record All(List<PrerequisiteRule> rules) implements PrerequisiteRule {
    public All {
      rules = List.copyOf(rules);
    }
  }

  record Any(List<PrerequisiteRule> rules) implements PrerequisiteRule {
    public Any {
      rules = List.copyOf(rules);
    }
  }

  record Conditional(
      PrerequisiteRule condition,
      PrerequisiteRule whenTrue,
      PrerequisiteRule whenFalse) implements PrerequisiteRule {}
}