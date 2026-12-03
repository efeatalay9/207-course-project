package usecase.checkprerequisites;

import java.math.BigDecimal;

/** Checks whether a recorded value reaches a required minimum. */
public final class MinimumValueRequirement {
  private MinimumValueRequirement() {}

  /** Returns needs review when the student's recorded value is missing. */
  public static String evaluate(BigDecimal recorded, BigDecimal required) {
    if (recorded == null) {
      return PrerequisiteEvaluation.NEEDS_REVIEW;
    }

    if (recorded.compareTo(required) >= 0) {
      return PrerequisiteEvaluation.MET;
    }

    return PrerequisiteEvaluation.NOT_MET;
  }
}