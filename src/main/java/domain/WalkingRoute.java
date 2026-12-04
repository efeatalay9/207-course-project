package domain;

import java.util.Objects;

/**
 * An estimated walk between two buildings on the same campus.
 *
 * <p>Estimates are building to building; time spent inside a building is not included.
 *
 * @param from where the walk starts
 * @param to where the walk ends
 * @param minutes the estimated walking time, rounded up to whole minutes
 * @param distanceMeters the route length in metres
 */
public record WalkingRoute(
    CampusBuilding from, CampusBuilding to, int minutes, int distanceMeters) {
  /** Requires both buildings, the same campus, and non-negative estimates. */
  public WalkingRoute {
    Objects.requireNonNull(from, "from");
    Objects.requireNonNull(to, "to");
    if (!from.sameCampusAs(to)) {
      throw new IllegalArgumentException("A walking route must stay on one campus.");
    }
    if (minutes < 0 || distanceMeters < 0) {
      throw new IllegalArgumentException("Walking time and distance cannot be negative.");
    }
  }

  /**
   * Returns the same route walked in the other direction.
   *
   * @return a route from {@code to} back to {@code from} with the same estimate
   */
  public WalkingRoute reversed() {
    return new WalkingRoute(to, from, minutes, distanceMeters);
  }
}
