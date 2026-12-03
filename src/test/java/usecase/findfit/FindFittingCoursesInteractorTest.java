package usecase.findfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import domain.CourseOffering;
import domain.SelectedSection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.findfit.CourseFitResult.Outcome;

class FindFittingCoursesInteractorTest {
  @Test
  void checksOnlyTheRequestedOfferingIdentitiesWithAnIndependentSnapshot() throws Exception {
    List<CourseOffering> catalog = LinkedCourseFitCheckerTest.fixture();
    AtomicInteger calls = new AtomicInteger();
    List<SelectedSection> selected = List.of(new SelectedSection("fit-CSC108H1", "LEC0101"));
    CourseFitCheck replacement =
        (offering, snapshot) -> {
          calls.incrementAndGet();
          assertEquals(selected, snapshot);
          assertEquals("fit-CSC148H1", offering.id());
          return new CourseFitResult(Outcome.NEEDS_REVIEW, List.of(), List.of());
        };
    FindFittingCoursesInteractor interactor =
        new FindFittingCoursesInteractor(new InMemoryOfferingLookup(catalog), replacement);
    FindFittingCoursesResponse result =
        interactor.execute(
            new FindFittingCoursesRequest(List.of("fit-CSC148H1", "fit-CSC148H1"), selected));
    assertEquals(1, calls.get());
    assertFalse(result.emptyTimetable());
    assertEquals(Outcome.NEEDS_REVIEW, result.entries().get(0).fit().outcome());
  }

  @Test
  void missingAndFailedLookupsAreUnavailableRatherThanNoFit() {
    CourseFitCheck unused =
        (offering, selected) -> {
          throw new AssertionError("No offering to check");
        };
    for (FindFittingCoursesInteractor interactor :
        List.of(
            new FindFittingCoursesInteractor(id -> Optional.empty(), unused),
            new FindFittingCoursesInteractor(
                id -> {
                  throw new CatalogAccessException("offline", null);
                },
                unused))) {
      FindFittingCoursesResponse result =
          interactor.execute(new FindFittingCoursesRequest(List.of("missing"), List.of()));
      assertTrue(result.emptyTimetable());
      assertNull(result.entries().get(0).fit());
      assertEquals("missing", result.entries().get(0).offeringId());
    }
  }

  @Test
  void realCheckerRoundTripShowsFitConflictAndUncertainty() throws Exception {
    List<CourseOffering> catalog = LinkedCourseFitCheckerTest.fixture();
    InMemoryOfferingLookup lookup = new InMemoryOfferingLookup(catalog);
    FindFittingCoursesInteractor interactor =
        new FindFittingCoursesInteractor(
            lookup, new LinkedCourseFitChecker(new usecase.overlaps.SectionOverlapChecker(lookup)));
    FindFittingCoursesResponse response =
        interactor.execute(
            new FindFittingCoursesRequest(
                List.of("fit-CSC148H1", "fit-CSC207H1", "fit-MAT137Y1"),
                List.of(new SelectedSection("fit-CSC108H1", "LEC0101"))));
    assertEquals(
        List.of(Outcome.FITS, Outcome.NO_FIT, Outcome.NEEDS_REVIEW),
        response.entries().stream().map(entry -> entry.fit().outcome()).toList());
  }
}
