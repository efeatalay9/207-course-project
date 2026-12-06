package interfaceadapter.generatetimetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import usecase.generatetimetable.GeneratedTimetables;
import usecase.generatetimetable.GeneratedTimetables.Outcome;
import usecase.generatetimetable.GeneratedTimetables.Status;
import usecase.generatetimetable.TimetableOption;

class GenerateTimetablesPresenterTest {
  @Test
  void explainsValidationOutcomesWithTheRelevantCourseSectionOrMethod() {
    Map<Status, String> messages =
        Map.of(
            Status.EMPTY_BASKET, "Add at least one course to the basket.",
            Status.BASKET_OFFERING_MISSING, "A basket offering is missing. Search for it again.",
            Status.DUPLICATE_COURSE, "Choose one offering per course.",
            Status.OFFERING_CANCELLED, "MAT100 is cancelled.",
            Status.NO_COMMON_SESSION, "Choose offerings with a published session in common.",
            Status.INVALID_COMPONENT_TYPES, "Select the required component types for MAT100.",
            Status.NO_USABLE_SECTION,
                "MAT100 has no usable PRA choice with these component types."
                    + " Check its section links and cancellation status.",
            Status.FIXED_SECTION_MISSING,
                "An existing timetable section is missing from the catalogue: LEC0101.",
            Status.FIXED_SECTION_CANCELLED,
                "MAT100 LEC0101 on your timetable is cancelled."
                    + " Remove or replace it before generating.",
            Status.CATALOGUE_UNAVAILABLE,
                "The catalogue could not be read. Search for the courses again.");
    for (var entry : messages.entrySet()) {
      var outcome = new Outcome(entry.getKey(), "MAT100", "LEC0101", "PRA");
      assertEquals(entry.getValue(), summary(outcome, List.of(), 0, List.of()));
    }
  }

  @Test
  void distinguishesEarlyAndExhaustedSearchesWithAndWithoutOptions() {
    var complete = new Outcome(Status.COMPLETE);
    var stopped = new Outcome(Status.STOPPED);
    assertEquals(
        "No complete combination satisfies the selected components and published section links.",
        summary(complete, List.of(), 0, List.of()));
    assertEquals(
        "Search stopped before finding a complete option. A timetable may still exist.",
        summary(stopped, List.of(), 0, List.of()));
    var options = List.of(new TimetableOption(List.of(), List.of(), List.of(), List.of(), 0, 0));
    assertTrue(
        summary(complete, options, 3, List.of())
            .startsWith("Compared all 3 complete combinations.\nShowing 1."));
    assertTrue(
        summary(stopped, options, 2, List.of("MAT100", "CSC100"))
            .startsWith(
                "Search stopped early. Showing the best complete options found so far. "
                    + "Check the published component requirements for MAT100, CSC100."
                    + " These choices use the component types you selected.\nShowing 1."));
  }

  private String summary(
      Outcome outcome, List<TimetableOption> options, int count, List<String> unverifiedCourses) {
    var presenter = new GenerateTimetablesPresenter();
    presenter.present(
        new GeneratedTimetables(List.of(), List.of(), options, count, outcome, unverifiedCourses));
    return presenter.summary();
  }
}
