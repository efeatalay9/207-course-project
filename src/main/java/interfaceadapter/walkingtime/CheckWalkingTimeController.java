package interfaceadapter.walkingtime;

import java.util.Objects;
import usecase.walkingtime.CheckWalkingTimeInputBoundary;
import usecase.walkingtime.CheckWalkingTimeRequest;

/** Turns "check my walks" actions from the view into use-case requests. */
public final class CheckWalkingTimeController {
  private final CheckWalkingTimeInputBoundary useCase;

  /**
   * Creates the controller.
   *
   * @param useCase the walking-time input boundary
   */
  public CheckWalkingTimeController(CheckWalkingTimeInputBoundary useCase) {
    this.useCase = Objects.requireNonNull(useCase, "useCase");
  }

  /**
   * Checks the walks between classes in one session.
   *
   * @param sessionCode the session shown on the timetable, or empty for the earliest one
   */
  public void check(String sessionCode) {
    useCase.execute(new CheckWalkingTimeRequest(sessionCode));
  }
}
