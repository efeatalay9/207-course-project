package usecase.walkingtime;

import java.time.Duration;
import java.time.LocalTime;

/**
 * U of T's convention: a class listed at 11:00 starts at 11:10, so back-to-back classes leave ten
 * minutes to walk, and every other gap gains the same ten minutes.
 */
public final class TenMinuteStartAllowance implements TransitionAllowance {
  /** The minutes between a listed start time and the actual start of class. */
  public static final int GRACE_MINUTES = 10;

  @Override
  public int availableMinutes(LocalTime previousEnd, LocalTime nextStart) {
    return (int) Duration.between(previousEnd, nextStart).toMinutes() + GRACE_MINUTES;
  }

  @Override
  public String description() {
    return "Classes start " + GRACE_MINUTES + " minutes after the listed time";
  }
}
