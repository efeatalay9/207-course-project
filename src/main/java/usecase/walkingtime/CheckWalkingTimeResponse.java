package usecase.walkingtime;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * The walks between consecutive classes, independent of any UI toolkit.
 *
 * @param sessionCode the session that was checked, or empty when no class has a time
 * @param allowanceDescription how available time was counted
 * @param walks every walk between consecutive classes, by day and then time
 */
public record CheckWalkingTimeResponse(
    String sessionCode, String allowanceDescription, List<Walk> walks) {
  /** Copies the list so callers cannot change the response. */
  public CheckWalkingTimeResponse {
    Objects.requireNonNull(sessionCode, "sessionCode");
    Objects.requireNonNull(allowanceDescription, "allowanceDescription");
    walks = List.copyOf(walks);
  }

  /**
   * Reports whether any walk is known to take longer than the time available.
   *
   * @return true if at least one walk has status {@link WalkStatus#TOO_LONG}
   */
  public boolean hasLongWalk() {
    return walks.stream().anyMatch(walk -> walk.status() == WalkStatus.TOO_LONG);
  }

  /**
   * One class the student walks from or to.
   *
   * @param courseCode for example CSC207H1
   * @param sectionName for example LEC0101
   * @param location the location text from the catalogue, possibly empty
   * @param buildingCode the building code read from the location, or empty if unknown
   * @param start the listed start time
   * @param end the listed end time
   */
  public record ClassStop(
      String courseCode,
      String sectionName,
      String location,
      String buildingCode,
      LocalTime start,
      LocalTime end) {}

  /**
   * The walk from one class to the next class on the same day.
   *
   * @param day the weekday of both classes
   * @param from the earlier class
   * @param to the later class
   * @param gapMinutes the minutes between the listed end and the listed start
   * @param availableMinutes the minutes available under the chosen rule
   * @param walkMinutes the estimated walk, when one is known
   * @param distanceMeters the route length, when one is known
   * @param status what the app could conclude about this walk
   * @param weeksUncertain true when either class does not meet every week, so the walk may not
   *     happen every week
   */
  public record Walk(
      DayOfWeek day,
      ClassStop from,
      ClassStop to,
      int gapMinutes,
      int availableMinutes,
      OptionalInt walkMinutes,
      OptionalInt distanceMeters,
      WalkStatus status,
      boolean weeksUncertain) {}

  /** What the app could conclude about one walk. */
  public enum WalkStatus {
    /** A known walk that fits in the available time. */
    OK,
    /** A known walk that takes longer than the available time. */
    TOO_LONG,
    /** Both classes are in the same building, so no walk is needed. */
    SAME_BUILDING,
    /** The classes are on different campuses; walking estimates do not apply. */
    DIFFERENT_CAMPUS,
    /** At least one class has no known building, for example online or not yet announced. */
    UNKNOWN_LOCATION,
    /** Both buildings are known but no walking estimate exists for the pair. */
    NO_ESTIMATE
  }
}
