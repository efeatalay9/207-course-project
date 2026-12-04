package dataaccess.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.CourseOffering;
import domain.SavedSection;
import domain.SelectedSection;
import domain.StatusFlag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.common.CatalogueScope;
import usecase.searchcourses.CourseCatalog;
import usecase.viewtimetable.OfferingLookup;

class CatalogueOfferingSourceTest {
  private static final CourseOffering CSC108 = offering("csc108-fall", "CSC108H1");
  private static final CourseOffering OTHER = offering("csc108-winter", "CSC108H1");

  private final Map<String, CourseOffering> cache = new HashMap<>();
  private final List<String> searches = new ArrayList<>();
  private final OfferingLookup lookup = id -> Optional.ofNullable(cache.get(id));
  // Like the live catalogue: a scoped search also makes the offerings available by ID.
  private final CourseCatalog catalog = new CourseCatalog() {
    @Override
    public List<CourseOffering> findByCode(String code) throws CatalogAccessException {
      throw new CatalogAccessException("Choose a term and a division.", null);
    }

    @Override
    public List<CourseOffering> findByCode(String code, CatalogueScope scope) {
      searches.add(code + " " + scope.session() + " " + scope.division());
      cache.put(CSC108.id(), CSC108);
      cache.put(OTHER.id(), OTHER);
      return List.of(CSC108, OTHER);
    }
  };
  private final CatalogueOfferingSource source = new CatalogueOfferingSource(lookup, catalog);

  private static CourseOffering offering(String id, String code) {
    return new CourseOffering(id, code, "Intro", "St. George", List.of("20269"), "F",
        StatusFlag.NO, List.of());
  }

  private static SavedSection saved(String id, String session, String division) {
    return new SavedSection(new SelectedSection(id, "LEC0101"), "CSC108H1", "Intro", "F",
        session, division);
  }

  @Test
  void alreadyLoadedOfferingIsReturnedWithoutSearching() throws Exception {
    cache.put(CSC108.id(), CSC108);

    assertEquals(Optional.of(CSC108), source.find(saved("csc108-fall", "20269", "ARTSC")));
    assertEquals(List.of(), searches);
  }

  @Test
  void afterRestartTheSavedCodeAndScopeFetchTheOfferingAgain() throws Exception {
    assertEquals(Optional.of(CSC108), source.find(saved("csc108-fall", "20269", "ARTSC")));

    assertEquals(List.of("CSC108H1 20269 ARTSC"), searches);
    assertTrue(lookup.findById("csc108-fall").isPresent(), "The grid can now draw it");
  }

  @Test
  void offeringGoneFromTheSearchIsReportedAsMissing() throws Exception {
    assertEquals(Optional.empty(), source.find(saved("csc108-summer", "20269", "ARTSC")));
  }

  @Test
  void searchResultIsUsedEvenIfTheLookupDoesNotKeepIt() throws Exception {
    CourseCatalog plain = new CourseCatalog() {
      @Override
      public List<CourseOffering> findByCode(String code) {
        return List.of();
      }

      @Override
      public List<CourseOffering> findByCode(String code, CatalogueScope scope) {
        return List.of(CSC108);
      }
    };

    assertEquals(Optional.of(CSC108), new CatalogueOfferingSource(lookup, plain)
        .find(saved("csc108-fall", "20269", "ARTSC")));
  }

  @Test
  void withoutSavedScopeOnlyTheLoadedCatalogueIsChecked() throws Exception {
    assertEquals(Optional.empty(), source.find(saved("csc108-fall", "", "")));
    assertEquals(Optional.empty(),
        source.find(SavedSection.of(new SelectedSection("csc108-fall", "LEC0101"))));
    assertEquals(List.of(), searches);
  }

  @Test
  void catalogueFailureIsPassedOn() {
    CourseCatalog offline = new CourseCatalog() {
      @Override
      public List<CourseOffering> findByCode(String code) {
        return List.of();
      }

      @Override
      public List<CourseOffering> findByCode(String code, CatalogueScope scope)
          throws CatalogAccessException {
        throw new CatalogAccessException("Could not reach the Timetable Builder", null);
      }
    };

    assertThrows(CatalogAccessException.class, () -> new CatalogueOfferingSource(lookup, offline)
        .find(saved("csc108-fall", "20269", "ARTSC")));
    assertThrows(NullPointerException.class, () -> new CatalogueOfferingSource(null, catalog));
    assertThrows(NullPointerException.class, () -> new CatalogueOfferingSource(lookup, null));
  }
}
