package usecase.openplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.CourseOffering;
import domain.SavedPlan;
import domain.SavedSection;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import domain.Timetable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import support.InMemoryPlanDataAccess;
import usecase.common.CatalogAccessException;
import usecase.plan.PlanAccessException;

class OpenPlanInteractorTest {
  private static final Instant SAVED = Instant.parse("2026-11-20T15:30:00Z");
  private static final List<SelectedSection> SAVED_SECTIONS = List.of(
      new SelectedSection("csc207-fall", "LEC0101"),
      new SelectedSection("csc207-fall", "TUT0201"));
  private static final CourseOffering CSC207 = new CourseOffering("csc207-fall", "CSC207H1",
      "Software Design", "St. George", List.of("20269"), "F", StatusFlag.NO, List.of(
          section("LEC0101"), section("TUT0201")));

  private final InMemoryPlanDataAccess plans = new InMemoryPlanDataAccess();
  private final Timetable timetable = new Timetable();
  private final List<String> events = new ArrayList<>();
  private final List<String> lookups = new ArrayList<>();
  private final Map<String, CourseOffering> catalogue = Map.of("csc207-fall", CSC207);
  private boolean offline;
  private final SavedOfferingSource source = saved -> {
    lookups.add(saved.selection().offeringId());
    if (offline) {
      throw new CatalogAccessException("Could not reach the Timetable Builder", null);
    }
    return Optional.ofNullable(catalogue.get(saved.selection().offeringId()));
  };
  private final OpenPlanOutputBoundary output = new OpenPlanOutputBoundary() {
    @Override
    public void presentOpened(OpenPlanResponse response) {
      events.add("opened " + response.location() + " " + response.sectionCount() + " "
          + response.savedAt() + " missing=" + labels(response.missing())
          + " unchecked=" + labels(response.unchecked()));
    }

    @Override
    public void presentNoLocation() {
      events.add("no location");
    }

    @Override
    public void presentUnsupportedVersion(String location, int version) {
      events.add("unsupported " + location + " v" + version);
    }

    @Override
    public void presentOpenFailed(String location, String reason) {
      events.add("failed " + location + ": " + reason);
    }
  };
  private final OpenPlanInteractor interactor =
      new OpenPlanInteractor(timetable, plans, source, output);

  private static Section section(String name) {
    return new Section(name, name.substring(0, 3), StatusFlag.NO, StatusFlag.NO, List.of(),
        List.of());
  }

  private static List<String> labels(List<SavedSection> sections) {
    return sections.stream().map(SavedSection::label).toList();
  }

  @Test
  void openingSavedPlanReplacesTheActiveTimetable() {
    timetable.addSection("mat137-year", "LEC0101");
    plans.put("fall.json", SavedPlan.of(1, SAVED, SAVED_SECTIONS));

    interactor.execute(new OpenPlanRequest("fall.json"));

    assertEquals(List.of("opened fall.json 2 2026-11-20T15:30:00Z missing=[] unchecked=[]"),
        events);
    assertEquals(SAVED_SECTIONS, timetable.selections());
    assertEquals(List.of("csc207-fall"), lookups, "Each offering is looked up only once");
  }

  @Test
  void sectionsNoLongerInTheCatalogueAreKeptAndNamedWithTheirSavedDetails() {
    SavedSection goneCourse = new SavedSection(new SelectedSection("mat137-year", "LEC0101"),
        "MAT137Y1", "Calculus", "Y", "20269", "ARTSC");
    SavedSection goneSection = new SavedSection(new SelectedSection("csc207-fall", "TUT0301"),
        "CSC207H1", "Software Design", "F", "", "");
    plans.put("fall.json", new SavedPlan(2, SAVED, List.of(
        SavedSection.of(new SelectedSection("csc207-fall", "LEC0101")), goneCourse, goneSection)));

    interactor.execute(new OpenPlanRequest("fall.json"));

    assertEquals(List.of("opened fall.json 3 2026-11-20T15:30:00Z missing=["
        + "MAT137Y1 Y LEC0101 (Calculus), CSC207H1 F TUT0301 (Software Design)] unchecked=[]"),
        events);
    assertEquals(3, timetable.selections().size(), "Missing sections keep their identifiers");
  }

  @Test
  void catalogueOutageIsReportedSeparatelyFromMissingSections() {
    offline = true;
    plans.put("fall.json", new SavedPlan(2, SAVED, List.of(new SavedSection(
        SAVED_SECTIONS.get(0), "CSC207H1", "Software Design", "F", "20269", "ARTSC"))));

    interactor.execute(new OpenPlanRequest("fall.json"));

    assertEquals(List.of("opened fall.json 1 2026-11-20T15:30:00Z missing=[] "
        + "unchecked=[CSC207H1 F LEC0101 (Software Design)]"), events);
    assertEquals(List.of(SAVED_SECTIONS.get(0)), timetable.selections());
  }

  @Test
  void missingOrBrokenFileKeepsTheCurrentPlan() {
    timetable.addSection("mat137-year", "LEC0101");

    interactor.execute(new OpenPlanRequest("missing.json"));
    plans.failWith(new PlanAccessException("The file is not a valid timetable plan.",
        new IllegalStateException("not json")));
    interactor.execute(new OpenPlanRequest("broken.json"));

    assertEquals(List.of("failed missing.json: The plan file does not exist.",
        "failed broken.json: The file is not a valid timetable plan."), events);
    assertEquals(List.of(new SelectedSection("mat137-year", "LEC0101")), timetable.selections());
  }

  @Test
  void unsupportedVersionKeepsTheCurrentPlan() {
    timetable.addSection("mat137-year", "LEC0101");
    int newer = SavedPlan.CURRENT_VERSION + 1;
    plans.put("future.json", SavedPlan.of(newer, SAVED, SAVED_SECTIONS));

    interactor.execute(new OpenPlanRequest("future.json"));

    assertEquals(List.of("unsupported future.json v" + newer), events);
    assertEquals(List.of(new SelectedSection("mat137-year", "LEC0101")), timetable.selections());
    assertEquals(List.of(), lookups, "Nothing is fetched for a plan that cannot be opened");
  }

  @Test
  void missingLocationIsReported() {
    interactor.execute(null);
    interactor.execute(new OpenPlanRequest(null));
    interactor.execute(new OpenPlanRequest(""));

    assertEquals(List.of("no location", "no location", "no location"), events);
  }

  @Test
  void responseCopiesItsLists() {
    List<SavedSection> missing = new ArrayList<>();
    OpenPlanResponse response = new OpenPlanResponse("a.json", 0, SAVED, missing, List.of());
    missing.add(SavedSection.of(SAVED_SECTIONS.get(0)));

    assertEquals(List.of(), response.missing());
    assertEquals(new OpenPlanResponse("a.json", 0, SAVED, List.of(), List.of()),
        new OpenPlanResponse("a.json", 0, SAVED));
    assertThrows(NullPointerException.class,
        () -> new OpenPlanResponse("a.json", 0, SAVED, null, List.of()));
    assertThrows(NullPointerException.class,
        () -> new OpenPlanResponse("a.json", 0, SAVED, List.of(), null));
  }

  @Test
  void requiresItsCollaborators() {
    assertThrows(NullPointerException.class,
        () -> new OpenPlanInteractor(null, plans, source, output));
    assertThrows(NullPointerException.class,
        () -> new OpenPlanInteractor(timetable, null, source, output));
    assertThrows(NullPointerException.class,
        () -> new OpenPlanInteractor(timetable, plans, null, output));
    assertThrows(NullPointerException.class,
        () -> new OpenPlanInteractor(timetable, plans, source, null));
  }
}
