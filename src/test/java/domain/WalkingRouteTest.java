package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WalkingRouteTest {
  private static final CampusBuilding BA = new CampusBuilding("St. George", "BA");
  private static final CampusBuilding MP = new CampusBuilding("St. George", "MP");

  @Test
  void reversingKeepsTheEstimate() {
    WalkingRoute route = new WalkingRoute(BA, MP, 3, 248);
    assertEquals(new WalkingRoute(MP, BA, 3, 248), route.reversed());
  }

  @Test
  void rejectsRoutesBetweenCampuses() {
    CampusBuilding scarborough = new CampusBuilding("Scarborough", "AA");
    assertThrows(
        IllegalArgumentException.class, () -> new WalkingRoute(BA, scarborough, 40, 30000));
  }

  @Test
  void rejectsNegativeEstimates() {
    assertThrows(IllegalArgumentException.class, () -> new WalkingRoute(BA, MP, -1, 248));
    assertThrows(IllegalArgumentException.class, () -> new WalkingRoute(BA, MP, 3, -5));
  }
}
