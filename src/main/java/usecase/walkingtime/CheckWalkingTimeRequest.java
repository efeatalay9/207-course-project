package usecase.walkingtime;

/**
 * Asks for the walks between classes in one academic session.
 *
 * @param sessionCode the session to check, such as 20269; blank or null means the earliest session
 *     that has timed meetings
 */
public record CheckWalkingTimeRequest(String sessionCode) {
  /** Normalizes a missing session to an empty string. */
  public CheckWalkingTimeRequest {
    sessionCode = sessionCode == null ? "" : sessionCode.strip();
  }
}
