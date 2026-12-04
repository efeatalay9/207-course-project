package dataaccess.walking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.CampusBuilding;
import domain.WalkingRoute;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JsonWalkingRouteGatewayTest {
  private static final CampusBuilding AA = new CampusBuilding("St. George", "AA");
  private static final CampusBuilding BB = new CampusBuilding("St. George", "BB");
  private static final CampusBuilding CC = new CampusBuilding("St. George", "CC");

  private static final String SAMPLE =
      """
      {"schemaVersion":1,"profiles":["walking"],"routes":[
        {"from":"St. George:AA","to":"St. George:BB","profile":"walking",
         "minutes":4,"distanceMeters":320,"personal":false},
        {"from":"St. George:AA","to":"St. George:CC","profile":"cycling",
         "minutes":2,"distanceMeters":500,"personal":false}
      ]}
      """;

  private static JsonWalkingRouteGateway gateway(String json) {
    return new JsonWalkingRouteGateway(new StringReader(json));
  }

  @Test
  void routeIsFoundInTheSavedDirection() {
    assertEquals(Optional.of(new WalkingRoute(AA, BB, 4, 320)), gateway(SAMPLE).findRoute(AA, BB));
  }

  @Test
  void routeIsFoundInTheReverseDirection() {
    assertEquals(Optional.of(new WalkingRoute(BB, AA, 4, 320)), gateway(SAMPLE).findRoute(BB, AA));
  }

  @Test
  void otherProfilesAndUnknownPairsHaveNoEstimate() {
    JsonWalkingRouteGateway gateway = gateway(SAMPLE);
    assertEquals(1, gateway.size());
    assertTrue(gateway.findRoute(AA, CC).isEmpty());
    assertTrue(gateway.findRoute(BB, CC).isEmpty());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"schemaVersion\":2,\"routes\":[]}",
        "{\"routes\":[]}",
        "[]",
        "not json",
        "{\"schemaVersion\":1,\"routes\":[{\"from\":\"BA\",\"to\":\"St. George:MP\","
            + "\"profile\":\"walking\",\"minutes\":1,\"distanceMeters\":1}]}",
        "{\"schemaVersion\":1,\"routes\":[{\"from\":\"St. George:BA\","
            + "\"to\":\"St. George:MP\",\"profile\":\"walking\",\"minutes\":-1,"
            + "\"distanceMeters\":1}]}"
      })
  void malformedDataIsRejected(String json) {
    assertThrows(WalkingDataException.class, () -> gateway(json));
  }

  @Test
  void missingFileIsReported() {
    assertThrows(
        WalkingDataException.class,
        () -> JsonWalkingRouteGateway.fromFile(Path.of("no-such-dir", "walking.json")));
  }

  @Test
  void savedCampusDataLoads() {
    JsonWalkingRouteGateway gateway =
        JsonWalkingRouteGateway.fromFile(JsonWalkingRouteGateway.DEFAULT_FILE);
    CampusBuilding bahen = new CampusBuilding("St. George", "BA");
    CampusBuilding mp = new CampusBuilding("St. George", "MP");

    assertEquals(2281, gateway.size());
    assertEquals(Optional.of(new WalkingRoute(bahen, mp, 3, 248)), gateway.findRoute(bahen, mp));
    assertEquals(Optional.of(new WalkingRoute(mp, bahen, 3, 248)), gateway.findRoute(mp, bahen));
  }
}
