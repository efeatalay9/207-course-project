package usecase.checkprerequisites;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/** Checks credits restricted to specific courses, subjects, or levels. */
public final class ScopedCreditRequirement {
  private ScopedCreditRequirement() {}

  /** Awarded credit with its subject and level, when known. */
  public record EarnedCourse(String subject, Integer level, BigDecimal credits) {
    /** Validates the subject, course level and earned credit value. */
    public EarnedCourse {
      if (subject != null && !subject.matches("[A-Z]{3,4}")) {
        throw new IllegalArgumentException("Invalid subject code");
      }
      if (level != null && (level < 100 || level > 900 || level % 100 != 0)) {
        throw new IllegalArgumentException("Invalid course level");
      }
      if (credits.signum() < 0 || credits.compareTo(BigDecimal.valueOf(100)) > 0) {
        throw new IllegalArgumentException("Threshold outside 0–100");
      }
    }
  }

  /** Counts eligible credits and reports whether they reach the minimum. */
  public static String evaluate(
      Set<String> completed,
      Map<String, EarnedCourse> earnedCourses,
      boolean historyComplete,
      Set<String> eligibleCodes,
      String subject,
      Integer level,
      Integer minimumLevel,
      BigDecimal minimumCredits) {
    BigDecimal subtotal = BigDecimal.ZERO;
    boolean unclassifiedCredits = !historyComplete;

    for (String code : completed) {
      if (!eligibleCodes.isEmpty() && !eligibleCodes.contains(code)) {
        continue;
      }

      EarnedCourse course = earnedCourses.get(code);
      if (course == null) {
        unclassifiedCredits = true;
      } else if (course.credits().signum() > 0) {
        if (subject != null && course.subject() == null) {
          unclassifiedCredits = true;
        } else if (subject != null && !subject.equals(course.subject())) {
          continue;
        } else if (course.level() == null && (level != null || minimumLevel != null)) {
          unclassifiedCredits = true;
        } else if ((level == null || level.equals(course.level()))
            && (minimumLevel == null || course.level() >= minimumLevel)) {
          subtotal = subtotal.add(course.credits());
        }
      }
    }

    if (subtotal.compareTo(minimumCredits) >= 0) {
      return PrerequisiteEvaluation.MET;
    }

    return unclassifiedCredits
        ? PrerequisiteEvaluation.NEEDS_REVIEW
        : PrerequisiteEvaluation.NOT_MET;
  }
}
