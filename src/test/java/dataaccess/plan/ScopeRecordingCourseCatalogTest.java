package dataaccess.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.CourseOffering;
import domain.StatusFlag;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogueScope;
import usecase.plan.CatalogueScopeLookup;
import usecase.searchcourses.CourseCatalog;

class ScopeRecordingCourseCatalogTest {
  private static final CourseOffering CSC108 = new CourseOffering("csc108-fall", "CSC108H1",
      "Intro", "St. George", List.of("20269"), "F", StatusFlag.NO, List.of());
  private static final CatalogueScope FALL_ARTS = new CatalogueScope("20269", "ARTSC");

  private final CourseCatalog inner = new CourseCatalog() {
    @Override
    public List<CourseOffering> findByCode(String code) {
      return List.of(CSC108);
    }

    @Override
    public List<CourseOffering> findByCode(String code, CatalogueScope scope) {
      return List.of(CSC108);
    }
  };
  private final ScopeRecordingCourseCatalog catalog = new ScopeRecordingCourseCatalog(inner);

  @Test
  void remembersTheScopeThatFoundEachOffering() throws Exception {
    assertEquals(Optional.empty(), catalog.scopeOf("csc108-fall"));

    assertEquals(List.of(CSC108), catalog.findByCode("CSC108H1", FALL_ARTS));

    assertEquals(Optional.of(FALL_ARTS), catalog.scopeOf("csc108-fall"));
  }

  @Test
  void unscopedSearchesPassThroughWithoutScope() throws Exception {
    assertEquals(List.of(CSC108), catalog.findByCode("CSC108H1"));
    assertEquals(List.of(CSC108), catalog.findByCode("CSC108H1", null));

    assertEquals(Optional.empty(), catalog.scopeOf("csc108-fall"));
    assertEquals(Optional.empty(), CatalogueScopeLookup.none().scopeOf("csc108-fall"));
    assertThrows(NullPointerException.class, () -> new ScopeRecordingCourseCatalog(null));
  }
}
