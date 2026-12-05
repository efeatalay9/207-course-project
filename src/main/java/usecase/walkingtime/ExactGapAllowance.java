package usecase.walkingtime;

import java.time.Duration;
import java.time.LocalTime;

/**
 * A strict rule that counts only the gap between the listed times, for activities that start on
 * the hour.
 */
public final class ExactGapAllowance implements TransitionAllowance {
  @Override
  public int availableMinutes(LocalTime previousEnd, LocalTime nextStart) {
    return (int) Duration.between(previousEnd, nextStart).toMinutes();
  }

  @Override
  public String description() {
    return "Only the gap between the listed times";
  }
}
