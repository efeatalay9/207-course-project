package dataaccess.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import support.CatalogFixtures;

class InMemoryOfferingLookupTest {
  @Test
  void findsOfferingsByIdAndReportsMissingOnes() {
    InMemoryOfferingLookup lookup =
        new InMemoryOfferingLookup(
            List.of(
                CatalogFixtures.offering("fall", "CSC108H1", "20269"),
                CatalogFixtures.offering("winter", "CSC108H1", "20271")));
    assertEquals("20271", lookup.findById("winter").orElseThrow().sessions().get(0));
    assertTrue(lookup.findById("missing").isEmpty());
  }
}
