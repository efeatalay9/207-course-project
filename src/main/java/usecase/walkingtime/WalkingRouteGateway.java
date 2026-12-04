package usecase.walkingtime;

import domain.CampusBuilding;
import domain.WalkingRoute;
import java.util.Optional;

/**
 * The walking-estimate port owned by the walking-time use case.
 *
 * <p>An implementation may read a saved file or call a routing service. The use case only needs
 * an estimate for one pair of buildings on the same campus.
 */
public interface WalkingRouteGateway {
  /**
   * Finds the estimated walk between two different buildings on the same campus.
   *
   * @param from the building the student leaves
   * @param to the building of the next class
   * @return the route from {@code from} to {@code to}, or empty when no estimate is known
   */
  Optional<WalkingRoute> findRoute(CampusBuilding from, CampusBuilding to);
}
