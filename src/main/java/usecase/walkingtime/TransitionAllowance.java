package usecase.walkingtime;

import java.time.LocalTime;

/**
 * Decides how many minutes a student has to get from one class to the next (Strategy pattern).
 *
 * <p>Different rules can be swapped in without changing the interactor: the U of T convention that
 * classes start ten minutes after the listed time, or a stricter rule that uses the exact gap.
 */
public interface TransitionAllowance {
  /**
   * Returns the minutes available between two classes on the same day.
   *
   * @param previousEnd when the earlier class is listed as ending
   * @param nextStart when the later class is listed as starting; not before {@code previousEnd}
   * @return the minutes the student can spend walking
   */
  int availableMinutes(LocalTime previousEnd, LocalTime nextStart);

  /**
   * Explains the rule to the student.
   *
   * @return a short description, for example "Classes start 10 minutes after the listed time"
   */
  String description();
}
