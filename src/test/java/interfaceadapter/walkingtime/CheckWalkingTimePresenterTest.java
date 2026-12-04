package interfaceadapter.walkingtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interfaceadapter.walkingtime.WalkingTimeViewModel.Level;
import interfaceadapter.walkingtime.WalkingTimeViewModel.Row;
import interfaceadapter.walkingtime.WalkingTimeViewModel.State;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import usecase.walkingtime.CheckWalkingTimeInputBoundary;
import usecase.walkingtime.CheckWalkingTimeRequest;
import usecase.walkingtime.CheckWalkingTimeResponse;
import usecase.walkingtime.CheckWalkingTimeResponse.ClassStop;
import usecase.walkingtime.CheckWalkingTimeResponse.Walk;
import usecase.walkingtime.CheckWalkingTimeResponse.WalkStatus;

class CheckWalkingTimePresenterTest {
  private static final ClassStop FROM =
      new ClassStop("CSC207H1", "LEC0101", "BA 1130", "BA", LocalTime.of(9, 0),
          LocalTime.of(10, 0));
  private static final ClassStop TO =
      new ClassStop("MAT137Y1", "LEC0201", "MP 102", "MP", LocalTime.of(10, 0),
          LocalTime.of(11, 0));
  private static final ClassStop ONLINE =
      new ClassStop("STA130H1", "LEC0101", "", "", LocalTime.of(10, 0), LocalTime.of(11, 0));

  private final WalkingTimeViewModel viewModel = new WalkingTimeViewModel();
  private final CheckWalkingTimePresenter presenter = new CheckWalkingTimePresenter(viewModel);

  private static Walk walk(WalkStatus status, ClassStop to, int minutes, boolean uncertain) {
    OptionalInt walkMinutes = minutes < 0 ? OptionalInt.empty() : OptionalInt.of(minutes);
    OptionalInt meters = minutes < 0 ? OptionalInt.empty() : OptionalInt.of(minutes * 80);
    return new Walk(DayOfWeek.MONDAY, FROM, to, 0, 10, walkMinutes, meters, status, uncertain);
  }

  private State present(Walk... walks) {
    presenter.present(new CheckWalkingTimeResponse("20269", "Rule", List.of(walks)));
    return viewModel.state();
  }

  @Test
  void startsWithHint() {
    assertTrue(viewModel.state().rows().isEmpty());
    assertFalse(viewModel.state().summary().isBlank());
  }

  @Test
  void walkThatFitsShowsEstimateAndAvailableTime() {
    State state = present(walk(WalkStatus.OK, TO, 9, false));

    Row row = state.rows().get(0);
    assertEquals("1 walk between classes", state.summary());
    assertEquals("Mon", row.day());
    assertEquals(
        "CSC207H1 LEC0101 (BA 1130) ends 10:00 to MAT137Y1 LEC0201 (MP 102) starts 10:00",
        row.title());
    assertEquals("9 min walk, 720 m, 10 min available", row.detail());
    assertEquals(Level.OK, row.level());
    assertEquals("Available time: Rule.", state.footnote());
    assertFalse(state.hasWarning());
  }

  @Test
  void longWalkIsWarning() {
    State state =
        present(walk(WalkStatus.TOO_LONG, TO, 11, false), walk(WalkStatus.OK, TO, 3, false));

    assertEquals("1 walk may make you late", state.summary());
    assertEquals(
        "11 min walk, 880 m, 10 min available - may be late", state.rows().get(0).detail());
    assertEquals(Level.WARNING, state.rows().get(0).level());
    assertTrue(state.hasWarning());
  }

  @Test
  void summariesCountSeveralWalks() {
    assertEquals(
        "2 walks may make you late",
        present(walk(WalkStatus.TOO_LONG, TO, 11, false), walk(WalkStatus.TOO_LONG, TO, 12, false))
            .summary());
    assertEquals(
        "2 walks between classes",
        present(walk(WalkStatus.OK, TO, 1, false), walk(WalkStatus.OK, TO, 2, false)).summary());
  }

  @Test
  void unconfirmedWalksAreInformationOnly() {
    List<Row> rows =
        present(
                walk(WalkStatus.SAME_BUILDING, FROM, 0, false),
                walk(WalkStatus.DIFFERENT_CAMPUS, TO, -1, false),
                walk(WalkStatus.UNKNOWN_LOCATION, ONLINE, -1, false),
                walk(WalkStatus.NO_ESTIMATE, TO, -1, true))
            .rows();

    assertEquals("Same building (BA), no walk", rows.get(0).detail());
    assertEquals("Different campuses - walking estimate does not apply", rows.get(1).detail());
    assertEquals("Location unknown or online - walk not checked", rows.get(2).detail());
    assertTrue(rows.get(2).title().endsWith("STA130H1 LEC0101 starts 10:00"));
    assertEquals("No walking estimate for BA to MP (not every week)", rows.get(3).detail());
    assertTrue(rows.stream().allMatch(row -> row.level() == Level.INFO));
  }

  @Test
  void noWalksAndFailuresShowMessage() {
    State empty = present();
    assertTrue(empty.rows().isEmpty());
    assertTrue(empty.summary().contains("nothing to walk"));

    presenter.presentFailure("Catalogue offline.");
    assertEquals(
        "Walking times could not be checked: Catalogue offline.", viewModel.state().summary());
  }

  @Test
  void controllerSendsTheSession() {
    List<String> asked = new ArrayList<>();
    CheckWalkingTimeInputBoundary useCase =
        (CheckWalkingTimeRequest request) -> asked.add(request.sessionCode());

    new CheckWalkingTimeController(useCase).check("20271");

    assertEquals(List.of("20271"), asked);
  }
}
