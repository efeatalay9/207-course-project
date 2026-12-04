package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CampusBuildingTest {
  @Test
  void readsBuildingCodeFromRoomLocation() {
    assertEquals(
        Optional.of(new CampusBuilding("St. George", "BA")),
        CampusBuilding.fromLocation("St. George", "BA 1130"));
  }

  @Test
  void acceptsBuildingWithoutRoomAndNormalisesCase() {
    assertEquals(
        Optional.of(new CampusBuilding("Scarborough", "IC")),
        CampusBuilding.fromLocation(" Scarborough ", "  ic  "));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "ONLINE", "Online - Synchronous", "B", "TBA-ROOM"})
  void noBuildingIsGuessedFromMissingOrNonBuildingText(String location) {
    assertTrue(CampusBuilding.fromLocation("St. George", location).isEmpty());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  "})
  void missingCampusGivesNoBuilding(String campus) {
    assertTrue(CampusBuilding.fromLocation(campus, "BA 1130").isEmpty());
  }

  @Test
  void keysRoundTripWithTheWalkingDataFormat() {
    CampusBuilding building = CampusBuilding.fromKey("University of Toronto at Mississauga:DV");
    assertEquals("University of Toronto at Mississauga", building.campus());
    assertEquals("DV", building.code());
    assertEquals("University of Toronto at Mississauga:DV", building.key());
  }

  @ParameterizedTest
  @ValueSource(strings = {"BA", ":BA", "St. George:", "St. George:ba"})
  void rejectsMalformedKeys(String key) {
    assertThrows(IllegalArgumentException.class, () -> CampusBuilding.fromKey(key));
  }

  @Test
  void rejectsBlankCampusOrBadCode() {
    assertThrows(IllegalArgumentException.class, () -> new CampusBuilding(" ", "BA"));
    assertThrows(IllegalArgumentException.class, () -> new CampusBuilding("St. George", "Bahen"));
  }

  @Test
  void comparesCampuses() {
    CampusBuilding bahen = new CampusBuilding("St. George", "BA");
    assertTrue(bahen.sameCampusAs(new CampusBuilding("St. George", "MP")));
    assertFalse(bahen.sameCampusAs(new CampusBuilding("Scarborough", "AA")));
  }
}
