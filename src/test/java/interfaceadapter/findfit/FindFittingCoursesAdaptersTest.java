package interfaceadapter.findfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.CourseOffering;
import domain.Timetable;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.findfit.CourseFitResult;
import usecase.findfit.FindFittingCoursesInteractor;
import usecase.findfit.FindFittingCoursesResponse;
import usecase.findfit.LinkedCourseFitChecker;
import usecase.overlaps.SectionOverlapChecker;
import usecase.searchcourses.OfferingResult;

class FindFittingCoursesAdaptersTest {
  @Test
  void publishesCurrentWorkButRejectsOutdatedSearchAndTimetableResults() throws Exception {
    List<CourseOffering> catalog =
        new JsonCatalogLoader().load(Path.of("examples/fit-courses.json"));
    InMemoryOfferingLookup lookup = new InMemoryOfferingLookup(catalog);
    Timetable timetable = new Timetable();
    FindFittingCoursesViewModel model = new FindFittingCoursesViewModel();
    FindFittingCoursesController controller =
        new FindFittingCoursesController(
            timetable,
            new FindFittingCoursesInteractor(
                lookup, new LinkedCourseFitChecker(new SectionOverlapChecker(lookup))),
            new FindFittingCoursesPresenter(model));
    FindFittingCoursesController.PreparedCheck first = controller.prepare(List.of("fit-CSC148H1"));
    assertFalse(first.publish(), "Uncomputed work must not publish");
    first.compute();
    assertTrue(first.publish());
    assertEquals(FindFittingCoursesViewModel.Tone.FIT, model.state().cards().get(0).tone());
    assertEquals(2, model.state().cards().get(0).suggestions().size());
    assertTrue(model.state().message().contains("No sections selected"));

    FindFittingCoursesController.PreparedCheck stale = controller.prepare(List.of("fit-CSC207H1"));
    stale.compute();
    timetable.addSection("fit-CSC108H1", "LEC0101");
    assertFalse(stale.publish());
    FindFittingCoursesController.PreparedCheck invalidated =
        controller.prepare(List.of("fit-CSC148H1"));
    invalidated.compute();
    controller.invalidate();
    assertFalse(invalidated.publish());
    FindFittingCoursesController.PreparedCheck latest = controller.prepare(List.of("fit-CSC207H1"));
    latest.compute();
    assertTrue(latest.publish());
    assertEquals(FindFittingCoursesViewModel.Tone.CONFLICT, model.state().cards().get(0).tone());
    assertTrue(model.state().cards().get(0).explanation().contains("CSC108H1 LEC0101"));
    assertEquals(1, timetable.selections().size());
  }

  @Test
  void formatsEveryDiagnosticAndClearsPreviousSuggestionsOnFailureOrEmptyResults()
      throws Exception {
    CourseOffering offering =
        new JsonCatalogLoader().load(Path.of("examples/fit-courses.json")).get(1);
    FindFittingCoursesViewModel model = new FindFittingCoursesViewModel();
    FindFittingCoursesPresenter presenter = new FindFittingCoursesPresenter(model);
    List<CourseFitResult.Diagnostic> diagnostics =
        java.util.Arrays.stream(CourseFitResult.Reason.values())
            .map(reason -> new CourseFitResult.Diagnostic(reason, "TUT0101", "CSC108H1", "LEC0101"))
            .toList();
    presenter.present(
        new FindFittingCoursesResponse(
            List.of(
                new FindFittingCoursesResponse.Entry(
                    offering.id(),
                    OfferingResult.from(offering),
                    new CourseFitResult(
                        CourseFitResult.Outcome.NEEDS_REVIEW, List.of(), diagnostics))),
            false));
    assertEquals(FindFittingCoursesViewModel.Tone.UNCERTAIN, model.state().cards().get(0).tone());
    assertTrue(model.state().cards().get(0).explanation().contains("verify recurrence"));
    presenter.present(
        new FindFittingCoursesResponse(
            List.of(new FindFittingCoursesResponse.Entry("gone", null, null)), false));
    assertEquals(FindFittingCoursesViewModel.Tone.UNAVAILABLE, model.state().cards().get(0).tone());
    assertTrue(model.state().cards().get(0).suggestions().isEmpty());
    presenter.present(new FindFittingCoursesResponse(List.of(), true));
    assertTrue(model.state().cards().isEmpty());
    assertTrue(model.state().message().contains("Search for a course"));
  }
}
