package usecase.checkprerequisites;

import java.math.BigDecimal;

/** Evaluates whether a student's history satisfies a single course requirement. */
public final class CourseRequirement {
  private static final BigDecimal PASSING_GRADE = BigDecimal.valueOf(50);

  private CourseRequirement() {}

  /** Returns the result for the required course and its optional grade cutoff. */
  public static String evaluate(
      boolean courseListed,
      boolean historyComplete,
      BigDecimal grade,
      BigDecimal minimumGrade) {
    if (!courseListed) {
      return historyComplete
          ? PrerequisiteEvaluation.NOT_MET
          : PrerequisiteEvaluation.NEEDS_REVIEW;
    }

    if (minimumGrade != null && grade == null) {
      return PrerequisiteEvaluation.NEEDS_REVIEW;
    }

    BigDecimal cutoff = minimumGrade == null ? PASSING_GRADE : minimumGrade;
    if (grade != null && grade.compareTo(cutoff) < 0) {
      return PrerequisiteEvaluation.NOT_MET;
    }

    return PrerequisiteEvaluation.MET;
  }
}