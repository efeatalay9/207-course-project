package usecase.replacesection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.CourseOffering;
import domain.LinkedSection;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import domain.Timetable;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.overlaps.SectionOverlapCheck;
import usecase.overlaps.SectionOverlapChecker;
import usecase.overlaps.SectionOverlapResult;
import usecase.replacesection.FindReplacementsResponse.Meeting;
import usecase.replacesection.FindReplacementsResponse.Option;
import usecase.viewtimetable.OfferingLookup;

class FindReplacementsInteractorTest {
  private static MeetingTime weekly(DayOfWeek day, int startHour, int endHour) {
    return new MeetingTime(day, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0), "20269",
        "BA1160", "WEEKLY", "ONCE_A_WEEK");
  }

  private static Section section(String name, StatusFlag cancelled, MeetingTime... meetings) {
    return new Section(name, name.substring(0, 3), cancelled, StatusFlag.NO, List.of(meetings),
        List.of());
  }

  // CSC207: LEC Tue 10-11; TUT0101 Mon 11-12 (full); TUT0102 Mon 10-11 clashes with MAT137;
  // TUT0103 Thu 13-14 fits; TUT0104 is cancelled; TUT0105 has no times yet.
  private static final CourseOffering CSC207 = new CourseOffering("csc207", "CSC207H1",
      "Software Design", "St. George", List.of("20269"), "F", StatusFlag.NO, List.of(
          section("LEC0101", StatusFlag.NO, weekly(DayOfWeek.TUESDAY, 10, 11)),
          section("TUT0101", StatusFlag.NO, weekly(DayOfWeek.MONDAY, 11, 12)),
          section("TUT0102", StatusFlag.NO, weekly(DayOfWeek.MONDAY, 10, 11)),
          section("TUT0103", StatusFlag.NO, weekly(DayOfWeek.THURSDAY, 13, 14)),
          section("TUT0104", StatusFlag.YES, weekly(DayOfWeek.FRIDAY, 9, 10)),
          section("TUT0105", StatusFlag.NO)));
  private static final CourseOffering MAT137 = new CourseOffering("mat137", "MAT137Y1",
      "Calculus", "St. George", List.of("20269"), "Y", StatusFlag.NO, List.of(
          section("LEC0101", StatusFlag.NO, weekly(DayOfWeek.MONDAY, 10, 11))));
  // UC-13 acceptance fixture: TUT0101 (linked to LEC0101) fills up. TUT0201 fits but is linked
  // only to LEC0201. TUT0102 fits and is linked to LEC0101, so it is the only legal option.
  private static final CourseOffering CSC148 = new CourseOffering("csc148", "CSC148H1",
      "Intro to CS", "St. George", List.of("20269"), "F", StatusFlag.NO, List.of(
          linked("LEC0101", weekly(DayOfWeek.MONDAY, 9, 10)),
          linked("LEC0201", weekly(DayOfWeek.MONDAY, 13, 14)),
          linked("TUT0101", weekly(DayOfWeek.TUESDAY, 9, 10), "LEC0101"),
          linked("TUT0102", weekly(DayOfWeek.WEDNESDAY, 9, 10), "LEC0101"),
          linked("TUT0201", weekly(DayOfWeek.THURSDAY, 9, 10), "LEC0201"),
          linked("TUT0301", weekly(DayOfWeek.FRIDAY, 9, 10), "LEC0101", "LEC0201")));
  private static final Map<String, CourseOffering> CATALOGUE =
      Map.of("csc207", CSC207, "mat137", MAT137, "csc148", CSC148);

  private static Section linked(String name, MeetingTime meeting, String... lectures) {
    List<LinkedSection> links = new ArrayList<>();
    for (String lecture : lectures) {
      links.add(new LinkedSection(lecture.substring(0, 3), lecture.substring(3)));
    }
    return new Section(name, name.substring(0, 3), StatusFlag.NO, StatusFlag.NO,
        List.of(meeting), links);
  }

  private final OfferingLookup lookup = id -> Optional.ofNullable(CATALOGUE.get(id));
  private final Timetable timetable = new Timetable();
  private final List<Object> events = new ArrayList<>();
  private final FindReplacementsOutputBoundary output = new FindReplacementsOutputBoundary() {
    @Override
    public void presentOptions(FindReplacementsResponse response) {
      events.add(response);
    }

    @Override
    public void presentNotSelected(String sectionName) {
      events.add("not selected " + sectionName);
    }

    @Override
    public void presentNoAlternatives(String courseCode, String sectionName) {
      events.add("none " + courseCode + " " + sectionName);
    }

    @Override
    public void presentFailure(String message) {
      events.add("failed " + message);
    }
  };

  private void selectAll() {
    timetable.addSection("csc207", "LEC0101");
    timetable.addSection("csc207", "TUT0101");
    timetable.addSection("mat137", "LEC0101");
  }

  @Test
  void ranksFittingSectionsFirstUsingTheSharedOverlapCheck() {
    selectAll();
    new FindReplacementsInteractor(timetable, lookup, new SectionOverlapChecker(lookup), output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));

    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertEquals("CSC207H1", response.courseCode());
    assertEquals("TUT0101", response.fullSection());
    assertEquals("csc207", response.offeringId());
    assertEquals(List.of("TUT0103", "TUT0105", "TUT0102"),
        response.options().stream().map(Option::sectionName).toList());

    Option fits = response.options().get(0);
    assertTrue(fits.fits());
    assertEquals(List.of(new Meeting(DayOfWeek.THURSDAY, LocalTime.of(13, 0),
        LocalTime.of(14, 0))), fits.meetings());
    Option unknown = response.options().get(1);
    assertTrue(unknown.timesUnknown());
    assertFalse(unknown.fits());
    Option clash = response.options().get(2);
    assertEquals(List.of("MAT137Y1 LEC0101"), clash.clashesWith());
    assertFalse(clash.fits());
  }

  @Test
  void checksCandidatesAgainstEverySelectionExceptTheFullOne() {
    selectAll();
    List<List<SelectedSection>> received = new ArrayList<>();
    SectionOverlapCheck spy = (candidates, selected) -> {
      received.add(candidates);
      received.add(selected);
      return List.of();
    };

    new FindReplacementsInteractor(timetable, lookup, spy, output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));

    assertEquals(List.of(new SelectedSection("csc207", "TUT0102"),
        new SelectedSection("csc207", "TUT0103"), new SelectedSection("csc207", "TUT0105")),
        received.get(0));
    assertEquals(List.of(new SelectedSection("csc207", "LEC0101"),
        new SelectedSection("mat137", "LEC0101")), received.get(1));
    // A missing result is treated as unknown rather than as a fit.
    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertTrue(response.options().stream().noneMatch(Option::fits));
  }

  @Test
  void onlyTutorialsLinkedToTheKeptLectureAreSuggested() {
    timetable.addSection("csc148", "LEC0101");
    timetable.addSection("csc148", "TUT0101");

    new FindReplacementsInteractor(timetable, lookup, new SectionOverlapChecker(lookup), output)
        .execute(new FindReplacementsRequest("csc148", "TUT0101"));

    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertEquals(List.of("TUT0102", "TUT0301"),
        response.options().stream().map(Option::sectionName).toList(),
        "TUT0201 fits in time but belongs to LEC0201");
  }

  @Test
  void replacementLectureMustBeLinkedToTheKeptTutorial() {
    timetable.addSection("csc148", "LEC0201");
    timetable.addSection("csc148", "TUT0301");
    FindReplacementsInteractor interactor =
        new FindReplacementsInteractor(timetable, lookup, (c, s) -> List.of(), output);

    interactor.execute(new FindReplacementsRequest("csc148", "LEC0201"));
    timetable.removeSection("csc148", "TUT0301");
    timetable.addSection("csc148", "TUT0201");
    interactor.execute(new FindReplacementsRequest("csc148", "LEC0201"));

    assertEquals(List.of("LEC0101"), ((FindReplacementsResponse) events.get(0)).options()
        .stream().map(Option::sectionName).toList());
    assertEquals("none CSC148H1 LEC0201", events.get(1), "TUT0201 only goes with LEC0201");
  }

  @Test
  void sectionNotInTheTimetableIsReported() {
    FindReplacementsInteractor interactor =
        new FindReplacementsInteractor(timetable, lookup, (c, s) -> List.of(), output);
    interactor.execute(new FindReplacementsRequest("csc207", "TUT0101"));
    interactor.execute(new FindReplacementsRequest(null, "TUT0101"));
    interactor.execute(new FindReplacementsRequest("csc207", null));
    interactor.execute(null);
    assertEquals(List.of("not selected TUT0101", "not selected TUT0101", "not selected ",
        "not selected "), events);
  }

  @Test
  void noOtherSectionOfTheSameTypeIsReported() {
    timetable.addSection("mat137", "LEC0101");
    timetable.addSection("gone", "LEC0101");
    timetable.addSection("csc207", "PRA0101");
    FindReplacementsInteractor interactor =
        new FindReplacementsInteractor(timetable, lookup, (c, s) -> List.of(), output);

    interactor.execute(new FindReplacementsRequest("mat137", "LEC0101"));
    interactor.execute(new FindReplacementsRequest("gone", "LEC0101"));
    interactor.execute(new FindReplacementsRequest("csc207", "PRA0101"));

    assertEquals(List.of("none MAT137Y1 LEC0101", "none  LEC0101", "none CSC207H1 PRA0101"),
        events);
  }

  @Test
  void sectionsAlreadySelectedAreNotOffered() {
    selectAll();
    timetable.addSection("csc207", "TUT0103");
    new FindReplacementsInteractor(timetable, lookup, new SectionOverlapChecker(lookup), output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));
    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertEquals(List.of("TUT0105", "TUT0102"),
        response.options().stream().map(Option::sectionName).toList());
  }

  @Test
  void catalogueFailureIsReported() {
    timetable.addSection("csc207", "TUT0101");
    OfferingLookup broken = id -> {
      throw new CatalogAccessException("Timetable Builder is unavailable.", null);
    };
    new FindReplacementsInteractor(timetable, broken, (c, s) -> List.of(), output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));
    assertEquals(List.of("failed Timetable Builder is unavailable."), events);
  }

  @Test
  void alternatingWeekOverlapIsPossibleRatherThanSure() {
    MeetingTime alternating = new MeetingTime(DayOfWeek.MONDAY, LocalTime.of(10, 0),
        LocalTime.of(11, 0), "20269", "BA1160", "BI_WEEKLY", "ONCE_A_WEEK");
    CourseOffering csc209 = new CourseOffering("csc209", "CSC209H1", "Systems Programming",
        "St. George", List.of("20269"), "F", StatusFlag.NO, List.of(
            section("TUT0101", StatusFlag.NO, weekly(DayOfWeek.MONDAY, 11, 12)),
            section("TUT0102", StatusFlag.NO, alternating),
            section("TUT0103", StatusFlag.NO)));
    Map<String, CourseOffering> catalogue = Map.of("csc209", csc209, "mat137", MAT137);
    OfferingLookup scoped = id -> Optional.ofNullable(catalogue.get(id));
    timetable.addSection("csc209", "TUT0101");
    timetable.addSection("mat137", "LEC0101");

    new FindReplacementsInteractor(timetable, scoped, new SectionOverlapChecker(scoped), output)
        .execute(new FindReplacementsRequest("csc209", "TUT0101"));

    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertEquals(List.of("TUT0103", "TUT0102"),
        response.options().stream().map(Option::sectionName).toList());
    Option tba = response.options().get(0);
    assertTrue(tba.timesUnknown());
    assertTrue(tba.uncertain());
    Option maybe = response.options().get(1);
    assertEquals(List.of(), maybe.clashesWith());
    assertEquals(List.of("MAT137Y1 LEC0101"), maybe.mayOverlapWith());
    assertFalse(maybe.fits());
    assertTrue(maybe.uncertain());
  }

  @Test
  void sureClashHidesPossibleOverlapWithTheSameSection() {
    selectAll();
    SectionOverlapCheck fake = (candidates, selected) -> {
      List<SectionOverlapResult> results = new ArrayList<>();
      for (SelectedSection candidate : candidates) {
        SelectedSection other = new SelectedSection("mat137", "LEC0101");
        results.add(new SectionOverlapResult(candidate, List.of(
            new SectionOverlapResult.Conflict(weekly(DayOfWeek.MONDAY, 9, 10), "MAT137Y1",
                other, weekly(DayOfWeek.MONDAY, 9, 10), false),
            new SectionOverlapResult.Conflict(weekly(DayOfWeek.MONDAY, 9, 10), "MAT137Y1",
                other, weekly(DayOfWeek.MONDAY, 9, 10), true)), false));
      }
      return results;
    };
    new FindReplacementsInteractor(timetable, lookup, fake, output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));
    Option first = ((FindReplacementsResponse) events.get(0)).options().get(0);
    assertEquals(List.of("MAT137Y1 LEC0101"), first.clashesWith());
    assertEquals(List.of(), first.mayOverlapWith());
    assertFalse(first.uncertain());
  }

  @Test
  void ordersByClashCountThenName() {
    selectAll();
    SectionOverlapCheck fake = (candidates, selected) -> {
      List<SectionOverlapResult> results = new ArrayList<>();
      for (SelectedSection candidate : candidates) {
        int clashes = candidate.sectionName().equals("TUT0102") ? 2 : 1;
        List<SectionOverlapResult.Conflict> conflicts = new ArrayList<>();
        for (int i = 0; i < clashes; i++) {
          conflicts.add(new SectionOverlapResult.Conflict(weekly(DayOfWeek.MONDAY, 9, 10),
              "X" + i, new SelectedSection("x", "LEC0" + i), weekly(DayOfWeek.MONDAY, 9, 10),
              true));
        }
        results.add(new SectionOverlapResult(candidate, conflicts, false));
      }
      return results;
    };
    new FindReplacementsInteractor(timetable, lookup, fake, output)
        .execute(new FindReplacementsRequest("csc207", "TUT0101"));
    FindReplacementsResponse response = (FindReplacementsResponse) events.get(0);
    assertEquals(List.of("TUT0103", "TUT0105", "TUT0102"),
        response.options().stream().map(Option::sectionName).toList());
  }

  @Test
  void requiresItsCollaboratorsAndValidData() {
    SectionOverlapCheck none = (c, s) -> List.of();
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsInteractor(null, lookup, none, output));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsInteractor(timetable, null, none, output));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsInteractor(timetable, lookup, null, output));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsInteractor(timetable, lookup, none, null));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsResponse(null, "", "", List.of()));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsResponse("", null, "", List.of()));
    assertThrows(NullPointerException.class,
        () -> new FindReplacementsResponse("", "", null, List.of()));
    assertThrows(NullPointerException.class,
        () -> new Option(null, List.of(), List.of(), false));
  }
}
