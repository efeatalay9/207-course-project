package interfaceadapter.replacesection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import interfaceadapter.replacesection.ReplaceSectionViewModel.OptionItem;
import interfaceadapter.viewtimetable.TimetableViewModel;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.replacesection.ApplyReplacementInputBoundary;
import usecase.replacesection.ApplyReplacementRequest;
import usecase.replacesection.FindReplacementsRequest;
import usecase.replacesection.FindReplacementsResponse;
import usecase.replacesection.FindReplacementsResponse.Meeting;
import usecase.replacesection.FindReplacementsResponse.Option;

class ReplaceSectionAdaptersTest {
  private final ReplaceSectionViewModel model = new ReplaceSectionViewModel();
  private final FindReplacementsPresenter presenter = new FindReplacementsPresenter(model);

  @Test
  void controllerPassesEachActionToItsUseCase() {
    List<Object> calls = new ArrayList<>();
    ApplyReplacementInputBoundary apply = new ApplyReplacementInputBoundary() {
      @Override
      public void execute(ApplyReplacementRequest request) {
        calls.add(request);
      }

      @Override
      public void undo() {
        calls.add("undo");
      }
    };
    ReplaceSectionController controller = new ReplaceSectionController(calls::add, apply);

    controller.find("csc207", "TUT0101");
    controller.apply("csc207", "TUT0101", "TUT0103");
    controller.undo();

    assertEquals(List.of(new FindReplacementsRequest("csc207", "TUT0101"),
        new ApplyReplacementRequest("csc207", "TUT0101", "TUT0103"), "undo"), calls);
  }

  @Test
  void optionsAreLabelledWithTimesAndVerdict() {
    Meeting thursday = new Meeting(DayOfWeek.THURSDAY, LocalTime.of(13, 0), LocalTime.of(14, 0));
    Meeting monday = new Meeting(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));
    presenter.presentOptions(new FindReplacementsResponse("csc207", "CSC207H1", "TUT0101", List.of(
        new Option("TUT0103", List.of(thursday, monday), List.of(), false),
        new Option("TUT0105", List.of(), List.of(), true),
        new Option("TUT0102", List.of(monday), List.of("MAT137Y1 LEC0101", "ECO101H1 LEC0101"),
            false))));

    ReplaceSectionViewModel.State state = model.state();
    assertEquals("1 section fits in place of CSC207H1 TUT0101.", state.heading());
    assertEquals("csc207", state.offeringId());
    assertEquals("TUT0101", state.fullSection());
    assertEquals(List.of(
        new OptionItem("TUT0103", "TUT0103 · Thu 13:00–14:00, Mon 10:00–11:00 · fits",
            true),
        new OptionItem("TUT0105", "TUT0105 · time TBA · check times", false),
        new OptionItem("TUT0102",
            "TUT0102 · Mon 10:00–11:00 · clashes with MAT137Y1 LEC0101, ECO101H1 LEC0101",
            false)), state.options());
    assertEquals(state.options().get(0).label(), state.options().get(0).toString());
  }

  @Test
  void headingCountsSeveralOrNoFits() {
    Meeting monday = new Meeting(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));
    presenter.presentOptions(new FindReplacementsResponse("csc207", "CSC207H1", "TUT0101", List.of(
        new Option("TUT0103", List.of(monday), List.of(), false),
        new Option("TUT0104", List.of(monday), List.of(), false))));
    assertEquals("2 sections fit in place of CSC207H1 TUT0101.", model.state().heading());

    presenter.presentOptions(new FindReplacementsResponse("csc207", "CSC207H1", "TUT0101", List.of(
        new Option("TUT0102", List.of(monday), List.of("MAT137Y1 LEC0101"), false))));
    assertEquals("No other section of CSC207H1 TUT0101 fits. The closest options are listed.",
        model.state().heading());
  }

  @Test
  void uncertainOptionsSayMayOverlapAndNoConfirmedFit() {
    Meeting monday = new Meeting(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));
    presenter.presentOptions(new FindReplacementsResponse("csc207", "CSC207H1", "TUT0101", List.of(
        new Option("TUT0102", List.of(monday), List.of(), List.of("MAT137Y1 LEC0101"), false),
        new Option("TUT0104", List.of(monday), List.of("ECO101H1 LEC0101"), false))));

    assertEquals("No confirmed fit yet for CSC207H1 TUT0101. Some options may fit, so check "
        + "their times.", model.state().heading());
    assertEquals(List.of(
        new OptionItem("TUT0102", "TUT0102 · Mon 10:00–11:00 · may overlap with MAT137Y1 LEC0101",
            false),
        new OptionItem("TUT0104", "TUT0104 · Mon 10:00–11:00 · clashes with ECO101H1 LEC0101",
            false)), model.state().options());

    presenter.presentOptions(new FindReplacementsResponse("csc207", "CSC207H1", "TUT0101", List.of(
        new Option("TUT0105", List.of(), List.of(), true))));
    assertEquals("No confirmed fit yet for CSC207H1 TUT0101. Some options may fit, so check "
        + "their times.", model.state().heading());
  }

  @Test
  void problemsClearTheOptions() {
    presenter.presentNotSelected("");
    assertEquals(new ReplaceSectionViewModel.State(
        "Choose a section from your timetable first.", "", "", List.of()), model.state());
    presenter.presentNotSelected("TUT0101");
    assertEquals("TUT0101 is not in your timetable.", model.state().heading());
    presenter.presentNoAlternatives("CSC207H1", "TUT0101");
    assertEquals("There is no other open, linked section to replace CSC207H1 TUT0101.",
        model.state().heading());
    presenter.presentNoAlternatives("", "LEC0101");
    assertEquals("There is no other open, linked section to replace LEC0101.",
        model.state().heading());
    presenter.presentFailure("Timetable Builder is unavailable.");
    assertEquals("Could not look for replacements. Timetable Builder is unavailable.",
        model.state().heading());
    assertThrows(NullPointerException.class, () -> model.update(null));
  }

  @Test
  void applyPresenterWritesTheTimetableStatus() {
    TimetableViewModel timetable = new TimetableViewModel();
    ApplyReplacementPresenter apply = new ApplyReplacementPresenter(timetable);

    apply.presentReplaced("TUT0101", "TUT0103");
    assertEquals("Replaced TUT0101 with TUT0103. Use Plan → Undo Replace to go back.",
        timetable.status());
    apply.presentInvalid("TUT0999 is no longer in your timetable.");
    assertEquals("TUT0999 is no longer in your timetable. Your timetable is unchanged.",
        timetable.status());
    apply.presentUndone("TUT0101", "TUT0103");
    assertEquals("Put TUT0101 back in place of TUT0103. Your other changes are kept.",
        timetable.status());
    apply.presentUndoUnavailable("TUT0103 was removed or TUT0101 was added back after the"
        + " replacement.");
    assertEquals("Cannot undo the replacement: TUT0103 was removed or TUT0101 was added back"
        + " after the replacement. Your timetable is unchanged.", timetable.status());
    apply.presentNothingToUndo();
    assertEquals("There is no replacement to undo.", timetable.status());
  }
}
