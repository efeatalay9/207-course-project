package usecase.generatetimetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.ComponentRequirements;
import domain.CourseOffering;
import domain.LinkedSection;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.viewtimetable.OfferingLookup;

class GenerateTimetablesInteractorTest {
  private static final String FALL = "20269";

  private static MeetingTime time(int start, int end) {
    return new MeetingTime(
        DayOfWeek.MONDAY,
        LocalTime.MIN.plusMinutes(start),
        LocalTime.MIN.plusMinutes(end),
        FALL,
        "",
        "WEEKLY",
        "ONCE_A_WEEK");
  }

  private static Section section(String name, MeetingTime... meetings) {
    return new Section(
        name, name.substring(0, 3), StatusFlag.NO, StatusFlag.NO, List.of(meetings), List.of());
  }

  private static CourseOffering course(String code, Section... sections) {
    return new CourseOffering(
        code, code, "", "", List.of(FALL), "F", StatusFlag.NO, List.of(sections));
  }

  private static BasketCourse pick(String id, String... types) {
    return new BasketCourse(id, List.of(types));
  }

  private static OfferingLookup lookup(CourseOffering... offerings) {
    return id -> Arrays.stream(offerings).filter(c -> c.id().equals(id)).findFirst();
  }

  private static GeneratedTimetables solve(
      GenerateTimetablesInteractor generate,
      List<BasketCourse> basket,
      List<SelectedSection> grid) {
    var result = new AtomicReference<GeneratedTimetables>();
    generate.execute(basket, grid, result::set);
    return result.get();
  }

  @Test
  void comparesEveryCompleteChoiceAgainstKeptSectionsBeforeRankingShortGaps() {
    var fixed = course("FIX", section("LEC0001", time(540, 600)));
    var a =
        course(
            "A",
            section("LEC0001", time(570, 615)),
            section("LEC0002", time(600, 660)),
            section("LEC0003", time(645, 705)));
    var b = course("B", section("LEC0001", time(780, 840)));
    var grid = List.of(new SelectedSection("FIX", "LEC0001"), new SelectedSection("A", "LEC0001"));
    var result =
        solve(
            new GenerateTimetablesInteractor(lookup(a, b, fixed)),
            List.of(pick("A", "LEC"), pick("B", "LEC")),
            grid);
    assertTrue(result.exhaustive());
    assertEquals(3, result.combinations());
    var first = result.options().get(0);
    assertEquals(
        List.of(
            grid.get(0), new SelectedSection("A", "LEC0002"), new SelectedSection("B", "LEC0001")),
        first.selections());
    assertEquals(0, first.shortGaps());
    assertEquals(2, result.options().get(1).shortGaps());
    assertEquals(List.of("FIX LEC0001 and A LEC0001"), result.options().get(2).conflicts());
    assertEquals(grid, result.baseline());
    assertTrue(result.message().contains("component requirements"));
  }

  @Test
  void retainsAllCoursesWhenEveryTimetableOverlapsAndShowsTheLeastConflict() {
    var a = course("A", section("LEC0001", time(480, 600)), section("LEC0002", time(510, 570)));
    var b = course("B", section("LEC0001", time(500, 550)));
    var c = course("C", section("TUT0001", time(570, 650)));
    var result =
        solve(
            new GenerateTimetablesInteractor(lookup(a, b, c)),
            List.of(pick("A", "LEC"), pick("B", "LEC"), pick("C", "TUT")),
            List.of());
    assertEquals(List.of(1, 2), result.options().stream().map(o -> o.conflicts().size()).toList());
    assertEquals(3, result.options().get(0).selections().size());
  }

  @Test
  void excludesCancelledAndUnlinkedChoicesAndRequiresAllReviewedMethods() {
    var good = section("LEC0101", time(600, 660));
    var other = section("LEC0201", time(720, 780));
    var lab =
        new Section(
            "PRA0101",
            "PRA",
            StatusFlag.NO,
            StatusFlag.NO,
            List.of(time(660, 720)),
            List.of(new LinkedSection("LEC", "0101")));
    var cancelled =
        new Section("PRA0201", "PRA", StatusFlag.YES, StatusFlag.NO, List.of(), List.of());
    var a =
        new CourseOffering(
            "A",
            "A",
            "",
            "",
            List.of(FALL),
            "F",
            StatusFlag.NO,
            List.of(good, other, lab, cancelled),
            new ComponentRequirements(true, List.of("LEC", "PRA"), List.of(), "note"));
    var generate = new GenerateTimetablesInteractor(lookup(a));
    var baskets = List.of(pick("A", "PRA", "LEC"));
    var result = solve(generate, baskets, List.of());
    assertEquals(1, result.combinations());
    assertEquals(2, result.options().get(0).selections().size());
    assertTrue(solve(generate, List.of(pick("A", "LEC")), List.of()).options().isEmpty());
  }

  @Test
  void incompleteSearchAndMissingDataNeverClaimToHaveFoundTheMinimum() {
    var a =
        course(
            "A",
            section("LEC0001"),
            section("LEC0002", time(600, 660)),
            section("LEC0003", time(700, 760)));
    var basket = List.of(pick("A", "LEC"));
    var limited = solve(new GenerateTimetablesInteractor(lookup(a), 2, 1), basket, List.of());
    assertFalse(limited.exhaustive());
    assertEquals(2, limited.combinations());
    assertEquals("LEC0002", limited.options().get(0).selections().get(0).sectionName());
    var all = solve(new GenerateTimetablesInteractor(lookup(a)), basket, List.of());
    assertFalse(all.options().get(2).warnings().isEmpty());
    var missing =
        solve(
            new GenerateTimetablesInteractor(lookup(a)),
            basket,
            List.of(new SelectedSection("missing", "LEC")));
    assertTrue(missing.message().contains("missing"));
    assertFalse(missing.exhaustive());
  }

  @Test
  void computesBreaksBetweenOccupiedIntervalsSeparatelyForEachDayAndSession() {
    var nested = time(540, 600);
    var thursday =
        new MeetingTime(
            DayOfWeek.THURSDAY, nested.start(), nested.end(), FALL, "", "WEEKLY", "ONCE_A_WEEK");
    var winter =
        new MeetingTime(
            DayOfWeek.MONDAY, nested.start(), nested.end(), "20271", "", "WEEKLY", "ONCE_A_WEEK");
    // 19, 20, 75 and 76 minute breaks; a nested interval and adjacency must not create another.
    assertEquals(
        2,
        TimetableOption.countShortGaps(
            List.of(
                time(480, 590),
                time(500, 530),
                time(590, 600),
                time(619, 630),
                time(650, 660),
                time(735, 750),
                time(826, 850),
                thursday,
                winter)));
  }

  @Test
  void explainsEmptyInvalidOrUnavailableInputs() {
    var a = course("A", section("LEC0101"));
    var b =
        new CourseOffering(
            "B", "B", "", "", List.of("20271"), "S", StatusFlag.NO, List.of(section("LEC0201")));
    var gen = new GenerateTimetablesInteractor(lookup(a, b));
    for (var basket :
        List.of(
            List.<BasketCourse>of(),
            List.of(pick("A", "LEC"), pick("A", "LEC")),
            List.of(pick("A", "LEC"), pick("B", "LEC")),
            List.of(pick("missing", "LEC")),
            List.of(pick("A", "PRA")))) {
      var result = solve(gen, basket, List.of());
      assertTrue(result.options().isEmpty());
      assertFalse(result.message().isEmpty());
    }
    var unavailable =
        solve(
            new GenerateTimetablesInteractor(
                id -> {
                  throw new CatalogAccessException("offline", null);
                }),
            List.of(pick("A", "LEC")),
            List.of());
    assertTrue(unavailable.message().contains("catalogue"));
  }
}
