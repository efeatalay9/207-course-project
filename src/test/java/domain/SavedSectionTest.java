package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SavedSectionTest {
  private static final SelectedSection TUTORIAL = new SelectedSection("csc207-fall", "TUT0101");

  @Test
  void labelUsesTheSavedCourseDetails() {
    SavedSection saved =
        new SavedSection(TUTORIAL, "CSC207H1", "Software Design", "F", "20269", "ARTSC");

    assertEquals("CSC207H1 F TUT0101 (Software Design)", saved.label());
    assertTrue(saved.hasCourseCode());
    assertTrue(saved.hasCatalogueScope());
  }

  @Test
  void labelFallsBackToTheOfferingIdWhenNothingWasSaved() {
    SavedSection saved = SavedSection.of(TUTORIAL);

    assertEquals("csc207-fall TUT0101", saved.label());
    assertFalse(saved.hasCourseCode());
    assertFalse(saved.hasCatalogueScope());
  }

  @Test
  void missingDetailsBecomeEmptyAndHalfScopeDoesNotCount() {
    SavedSection saved = new SavedSection(TUTORIAL, " CSC207H1 ", null, null, "20269", null);

    assertEquals("CSC207H1", saved.courseCode());
    assertEquals("", saved.courseTitle());
    assertEquals("", saved.term());
    assertEquals("", saved.catalogueDivision());
    assertFalse(saved.hasCatalogueScope());
    assertFalse(new SavedSection(TUTORIAL, "", "", "", "", "ARTSC").hasCatalogueScope());
    assertEquals("CSC207H1 TUT0101", saved.label());
  }

  @Test
  void requiresTheSelection() {
    assertThrows(NullPointerException.class, () -> SavedSection.of(null));
  }
}
