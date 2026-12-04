package usecase.exportplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.StatusFlag;
import domain.Timetable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.viewtimetable.OfferingLookup;

class ExportPlanInteractorTest {
  private static final LocalTime TEN = LocalTime.of(10, 0);
  private static final LocalTime ELEVEN = LocalTime.of(11, 0);
  // Fall 2026: Tuesday Sept 8 to Monday Dec 7, with Thanksgiving and reading week off.
  private static final TermDates FALL = new TermDates(LocalDate.of(2026, 9, 8),
      LocalDate.of(2026, 12, 7), List.of(LocalDate.of(2026, 9, 7), LocalDate.of(2026, 10, 12),
          LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 30),
          LocalDate.of(2027, 1, 4)));
  private static final TermDates WINTER =
      new TermDates(LocalDate.of(2027, 1, 11), LocalDate.of(2027, 4, 9), List.of());

  private final Timetable timetable = new Timetable();
  private final List<String> outcomes = new ArrayList<>();
  private final List<CalendarEvent> written = new ArrayList<>();
  private ExportPlanResponse response;
  private List<String> skippedWithoutFile;

  private final ExportPlanOutputBoundary output = new ExportPlanOutputBoundary() {
    @Override
    public void presentExported(ExportPlanResponse exported) {
      response = exported;
      outcomes.add("exported");
    }

    @Override
    public void presentNothingToExport() {
      outcomes.add("nothing");
    }

    @Override
    public void presentNoClassTimes(List<String> skipped) {
      skippedWithoutFile = skipped;
      outcomes.add("no class times");
    }

    @Override
    public void presentNoLocation() {
      outcomes.add("no location");
    }

    @Override
    public void presentExportFailed(String location, String reason) {
      outcomes.add("failed " + location + ": " + reason);
    }
  };

  private final CalendarWriter writer = (location, events) -> written.addAll(events);
  private final TermDatesLookup terms =
      session -> Optional.ofNullable(Map.of("20269", FALL, "20271", WINTER).get(session));

  private static MeetingTime meeting(DayOfWeek day, String session, String repetition) {
    return new MeetingTime(day, TEN, ELEVEN, session, "BA 1130", repetition, "");
  }

  private static Section section(String name, MeetingTime... meetings) {
    return new Section(name, "LEC", StatusFlag.NO, StatusFlag.NO, List.of(meetings), List.of());
  }

  private static CourseOffering offering(String id, List<String> sessions, Section... sections) {
    return new CourseOffering(id, "CSC207H1", "Software Design", "St. George", sessions, "F",
        StatusFlag.NO, List.of(sections));
  }

  private ExportPlanInteractor interactor(CourseOffering... catalogue) {
    OfferingLookup lookup = id -> List.of(catalogue).stream()
        .filter(o -> o.id().equals(id)).findFirst();
    return new ExportPlanInteractor(timetable, lookup, terms, writer, output);
  }

  @Test
  void weeklyClassStartsOnItsFirstWeekdayAndSkipsDaysOffOnThatWeekday() {
    timetable.addSection("csc207", "LEC0101");
    interactor(offering("csc207", List.of("20269"),
        section("LEC0101", meeting(DayOfWeek.MONDAY, "20269", "WEEKLY"))))
        .execute(new ExportPlanRequest("fall.ics"));

    assertEquals(List.of("exported"), outcomes);
    assertEquals(new ExportPlanResponse("fall.ics", 1, List.of()), response);
    CalendarEvent event = written.get(0);
    assertEquals("CSC207H1 LEC0101", event.title());
    assertEquals("BA 1130", event.location());
    assertEquals("Software Design", event.description());
    assertEquals(LocalDate.of(2026, 9, 14), event.firstDate());
    assertEquals(TEN, event.start());
    assertEquals(ELEVEN, event.end());
    assertEquals(LocalDate.of(2026, 12, 7), event.lastDate());
    assertEquals(1, event.weekInterval());
    assertEquals(List.of(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 26)),
        event.skippedDates());
  }

  @Test
  void everySecondWeekClassOnlySkipsDaysOnItsOwnWeeks() {
    timetable.addSection("csc207", "TUT0101");
    interactor(offering("csc207", List.of("20269"),
        section("TUT0101", meeting(DayOfWeek.TUESDAY, "20269", "BI_WEEKLY"))))
        .execute(new ExportPlanRequest("fall.ics"));

    CalendarEvent event = written.get(0);
    assertEquals(LocalDate.of(2026, 9, 8), event.firstDate());
    assertEquals(2, event.weekInterval());
    // Oct 27 is 7 weeks after Sept 8, so this class does not meet that week anyway.
    assertEquals(List.of(), event.skippedDates());
  }

  @Test
  void meetingWithoutSessionRunsInEveryTermOfTheOffering() {
    timetable.addSection("csc207", "LEC0101");
    interactor(offering("csc207", List.of("20269", "20271"),
        section("LEC0101", meeting(DayOfWeek.FRIDAY, "", "WEEKLY"))))
        .execute(new ExportPlanRequest("year.ics"));

    assertEquals(2, response.eventCount());
    assertEquals(LocalDate.of(2026, 9, 11), written.get(0).firstDate());
    assertEquals(List.of(LocalDate.of(2026, 10, 30)), written.get(0).skippedDates());
    assertEquals(LocalDate.of(2027, 1, 15), written.get(1).firstDate());
  }

  @Test
  void sectionsThatCannotBeExportedAreListed() {
    timetable.addSection("csc207", "LEC0101");
    timetable.addSection("csc207", "LEC9999");
    timetable.addSection("csc207", "LEC5101");
    timetable.addSection("gone", "LEC0101");
    timetable.addSection("broken", "LEC0101");
    CourseOffering csc207 = offering("csc207", List.of("20269"),
        section("LEC0101", meeting(DayOfWeek.MONDAY, "20269", "WEEKLY")),
        section("LEC5101", meeting(DayOfWeek.MONDAY, "20265", "WEEKLY")));
    OfferingLookup lookup = id -> {
      if (id.equals("broken")) {
        throw new CatalogAccessException("offline", new RuntimeException());
      }
      return id.equals("csc207") ? Optional.of(csc207) : Optional.empty();
    };
    new ExportPlanInteractor(timetable, lookup, terms, writer, output)
        .execute(new ExportPlanRequest("fall.ics"));

    assertEquals(List.of("csc207 LEC9999 (not found in the catalogue)",
        "CSC207H1 LEC5101 (no class times with known term dates)",
        "gone LEC0101 (not found in the catalogue)",
        "broken LEC0101 (not found in the catalogue)"), response.skipped());
    assertEquals(1, response.eventCount());
  }

  @Test
  void termTooShortForTheWeekdayGivesNoEvent() {
    TermDates oneDay = new TermDates(LocalDate.of(2026, 9, 8), LocalDate.of(2026, 9, 8),
        List.of());
    timetable.addSection("csc207", "LEC0101");
    CourseOffering csc207 = offering("csc207", List.of("20269"),
        section("LEC0101", meeting(DayOfWeek.MONDAY, "20269", "WEEKLY")));
    new ExportPlanInteractor(timetable, id -> Optional.of(csc207),
        session -> Optional.of(oneDay), writer, output)
        .execute(new ExportPlanRequest("fall.ics"));

    assertEquals(List.of("no class times"), outcomes);
    assertEquals(List.of("CSC207H1 LEC0101 (no class times with known term dates)"),
        skippedWithoutFile);
    assertEquals(List.of(), written);
  }

  @Test
  void emptyTimetableHasNothingToExport() {
    interactor().execute(new ExportPlanRequest("fall.ics"));

    assertEquals(List.of("nothing"), outcomes);
  }

  @Test
  void missingLocationIsRejectedBeforeAnythingElse() {
    ExportPlanInteractor interactor = interactor();
    interactor.execute(null);
    interactor.execute(new ExportPlanRequest(null));
    interactor.execute(new ExportPlanRequest("  "));

    assertEquals(List.of("no location", "no location", "no location"), outcomes);
  }

  @Test
  void writerFailureIsReported() {
    timetable.addSection("csc207", "LEC0101");
    CourseOffering csc207 = offering("csc207", List.of("20269"),
        section("LEC0101", meeting(DayOfWeek.MONDAY, "20269", "WEEKLY")));
    CalendarWriter failing = (location, events) -> {
      throw new CalendarExportException("Disk full.");
    };
    new ExportPlanInteractor(timetable, id -> Optional.of(csc207), terms, failing, output)
        .execute(new ExportPlanRequest("fall.ics"));

    assertEquals(List.of("failed fall.ics: Disk full."), outcomes);
  }

  @Test
  void constructorRejectsMissingParts() {
    OfferingLookup lookup = id -> Optional.empty();
    assertThrows(NullPointerException.class,
        () -> new ExportPlanInteractor(null, lookup, terms, writer, output));
    assertThrows(NullPointerException.class,
        () -> new ExportPlanInteractor(timetable, null, terms, writer, output));
    assertThrows(NullPointerException.class,
        () -> new ExportPlanInteractor(timetable, lookup, null, writer, output));
    assertThrows(NullPointerException.class,
        () -> new ExportPlanInteractor(timetable, lookup, terms, null, output));
    assertThrows(NullPointerException.class,
        () -> new ExportPlanInteractor(timetable, lookup, terms, writer, null));
  }
}
