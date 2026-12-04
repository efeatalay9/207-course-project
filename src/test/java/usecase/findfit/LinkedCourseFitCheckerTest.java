package usecase.findfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.ComponentRequirements;
import domain.CourseOffering;
import domain.LinkedSection;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.findfit.CourseFitResult.Outcome;
import usecase.findfit.CourseFitResult.Reason;
import usecase.overlaps.SectionOverlapChecker;

class LinkedCourseFitCheckerTest {
  private static final ComponentRequirements REQUIRED =
      new ComponentRequirements(true, List.of("LEC", "TUT"), List.of(), "Explicit test rule");

  @Test
  void searchesCompleteLinkedChoicesAndAllowsBackToBackWithoutEditingInput() throws Exception {
    List<CourseOffering> catalog = fixture();
    CourseOffering target = catalog.get(1);
    List<SelectedSection> selected =
        new ArrayList<>(List.of(new SelectedSection("fit-CSC108H1", "LEC0101")));
    CourseFitResult result = check(target, selected, catalog);
    assertEquals(Outcome.FITS, result.outcome());
    assertEquals(
        List.of(
            new SelectedSection(target.id(), "LEC0101"),
            new SelectedSection(target.id(), "TUT0201")),
        result.suggestion());
    assertEquals(List.of(new SelectedSection("fit-CSC108H1", "LEC0101")), selected);
  }

  @Test
  void everyTutorialConflictingDoesNotCertifyTheLectureAlone() throws Exception {
    List<CourseOffering> catalog = fixture();
    CourseFitResult result =
        check(catalog.get(2), List.of(new SelectedSection("fit-CSC108H1", "LEC0101")), catalog);
    assertEquals(Outcome.NO_FIT, result.outcome());
    assertTrue(result.suggestion().isEmpty());
    assertTrue(result.diagnostics().stream().anyMatch(d -> d.reason() == Reason.OVERLAP));
  }

  @Test
  void rejectsAnInternalOverlapAndAllLecturesConflicting() throws Exception {
    CourseOffering internal =
        offering(List.of(section("LEC0101", 10), section("TUT0101", 10)), REQUIRED);
    assertEquals(Outcome.NO_FIT, check(internal, List.of(), List.of(internal)).outcome());
    CourseOffering external = fixture().get(0);
    CourseOffering blocked =
        offering(List.of(section("LEC0101", 10), section("TUT0101", 13)), REQUIRED);
    assertEquals(
        Outcome.NO_FIT,
        check(
                blocked,
                List.of(new SelectedSection(external.id(), "LEC0101")),
                List.of(blocked, external))
            .outcome());
  }

  @Test
  void fixedLectureIsNeverReplacedEvenWhenAnotherWouldFit() throws Exception {
    CourseOffering candidate =
        offering(
            List.of(section("LEC0101", 10), section("LEC0201", 12), section("TUT0101", 14)),
            REQUIRED);
    CourseOffering external = fixture().get(0);
    List<CourseOffering> catalog = List.of(candidate, external);
    List<SelectedSection> selected = List.of(new SelectedSection(external.id(), "LEC0101"));
    assertEquals(Outcome.FITS, check(candidate, selected, catalog).outcome());
    assertEquals(
        Outcome.NO_FIT,
        check(
                candidate,
                List.of(selected.get(0), new SelectedSection("candidate", "LEC0101")),
                catalog)
            .outcome());
  }

  @Test
  void validatesLinksInBothDirectionsAndHandlesMissingTargets() throws Exception {
    Section lecture = linked("LEC0101", 9, new LinkedSection("TUT", "0201"));
    CourseOffering wrong =
        offering(
            List.of(
                lecture,
                section("TUT0101", 11),
                linked("TUT0201", 9, new LinkedSection("LEC", "0101"))),
            REQUIRED);
    assertEquals(Outcome.NO_FIT, check(wrong, List.of(), List.of(wrong)).outcome());
    CourseOffering dangling =
        offering(
            List.of(section("LEC0101", 9), linked("TUT0101", 11, new LinkedSection("LEC", "9999"))),
            REQUIRED);
    assertEquals(Outcome.NEEDS_REVIEW, check(dangling, List.of(), List.of(dangling)).outcome());
  }

  @Test
  void missingOrUnknownRequirementsAndTimesStayUncertain() throws Exception {
    List<CourseOffering> catalog = fixture();
    assertEquals(Outcome.NEEDS_REVIEW, check(catalog.get(3), List.of(), catalog).outcome());
    assertEquals(Outcome.NEEDS_REVIEW, check(catalog.get(4), List.of(), catalog).outcome());
    CourseOffering missing = offering(List.of(section("LEC0101", 9)), REQUIRED);
    assertEquals(Outcome.NEEDS_REVIEW, check(missing, List.of(), List.of(missing)).outcome());
    CourseOffering extra =
        offering(
            List.of(section("LEC0101", 9), section("TUT0101", 11), section("PRA0101", 13)),
            REQUIRED);
    assertEquals(Outcome.NEEDS_REVIEW, check(extra, List.of(), List.of(extra)).outcome());
  }

  @Test
  void existingMissingSectionsAndMultiplePinnedSectionsStayVisible() throws Exception {
    CourseOffering offering =
        offering(
            List.of(section("LEC0101", 9), section("LEC0201", 10), section("TUT0101", 11)),
            REQUIRED);
    assertEquals(
        Outcome.NEEDS_REVIEW,
        check(offering, List.of(new SelectedSection("candidate", "LEC9999")), List.of(offering))
            .outcome());
    assertEquals(
        Outcome.NEEDS_REVIEW,
        check(offering, List.of(new SelectedSection("gone", "LEC0101")), List.of(offering))
            .outcome());
    assertEquals(
        Outcome.NO_FIT,
        check(
                offering,
                List.of(
                    new SelectedSection("candidate", "LEC0101"),
                    new SelectedSection("candidate", "LEC0201")),
                List.of(offering))
            .outcome());
  }

  @Test
  void optionalComponentsAreOnlyIncludedWhenAlreadySelected() throws Exception {
    ComponentRequirements rule =
        new ComponentRequirements(true, List.of("LEC"), List.of("TUT"), "Optional tutorial");
    CourseOffering candidate =
        offering(List.of(section("LEC0101", 9), section("TUT0101", 9)), rule);
    assertEquals(1, check(candidate, List.of(), List.of(candidate)).suggestion().size());
    assertEquals(
        Outcome.NO_FIT,
        check(candidate, List.of(new SelectedSection("candidate", "TUT0101")), List.of(candidate))
            .outcome());
  }

  @Test
  void requiredPracticalParticipatesInTheCompleteChoice() throws Exception {
    ComponentRequirements rule =
        new ComponentRequirements(
            true, List.of("LEC", "TUT", "PRA"), List.of(), "All three required");
    CourseOffering candidate =
        offering(
            List.of(
                section("LEC0101", 9),
                section("TUT0101", 11),
                linked("PRA0101", 13, new LinkedSection("TUT", "0101"))),
            rule);
    assertEquals(3, check(candidate, List.of(), List.of(candidate)).suggestion().size());
  }

  @Test
  void cancellationAndUnknownCancellationDoNotProduceFalseFits() throws Exception {
    CourseOffering normal =
        offering(List.of(section("LEC0101", 9), section("TUT0101", 11)), REQUIRED);
    for (StatusFlag flag : List.of(StatusFlag.YES, StatusFlag.UNKNOWN)) {
      CourseOffering candidate =
          new CourseOffering(
              normal.id(),
              normal.code(),
              "",
              "",
              List.of("20269"),
              "F",
              flag,
              normal.sections(),
              REQUIRED);
      assertEquals(
          flag == StatusFlag.YES ? Outcome.NO_FIT : Outcome.NEEDS_REVIEW,
          check(candidate, List.of(), List.of(candidate)).outcome());
    }
    Section cancelled =
        new Section(
            "TUT0101",
            "TUT",
            StatusFlag.YES,
            StatusFlag.NO,
            section("TUT0101", 11).meetings(),
            List.of());
    CourseOffering candidate = offering(List.of(section("LEC0101", 9), cancelled), REQUIRED);
    assertEquals(Outcome.NO_FIT, check(candidate, List.of(), List.of(candidate)).outcome());
  }

  @Test
  void nonoverlappingBiWeeklyMeetingsFitButBlankSessionsRemainUnknown() throws Exception {
    for (MeetingTime meeting :
        List.of(
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(11, 0),
                LocalTime.of(12, 0),
                "20269",
                "",
                "BI_WEEKLY",
                ""),
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(11, 0),
                LocalTime.of(12, 0),
                "",
                "",
                "WEEKLY",
                "ONCE_A_WEEK"))) {
      Section tutorial =
          new Section("TUT0101", "TUT", StatusFlag.NO, StatusFlag.NO, List.of(meeting), List.of());
      CourseOffering candidate = offering(List.of(section("LEC0101", 9), tutorial), REQUIRED);
      assertEquals(
          meeting.session().isBlank() ? Outcome.NEEDS_REVIEW : Outcome.FITS,
          check(candidate, List.of(), List.of(candidate)).outcome());
    }
  }

  @Test
  void biWeeklySelectionOnlyRequiresReviewWhenItsIntervalCouldOverlap() throws Exception {
    CourseOffering candidate =
        offering(
            List.of(section("LEC0101", 9)),
            new ComponentRequirements(true, List.of("LEC"), List.of(), "Lecture only"));
    List<MeetingTime> meetings =
        List.of(
            new MeetingTime(
                DayOfWeek.FRIDAY,
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                "20269",
                "",
                "BI_WEEKLY",
                ""),
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                "20269",
                "",
                "BI_WEEKLY",
                ""),
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                "20271",
                "",
                "BI_WEEKLY",
                ""),
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                "20269",
                "",
                "BI_WEEKLY",
                ""));
    for (int index = 0; index < meetings.size(); index++) {
      Section lab =
          new Section(
              "PRA0101",
              "PRA",
              StatusFlag.NO,
              StatusFlag.NO,
              List.of(meetings.get(index)),
              List.of());
      CourseOffering existing =
          new CourseOffering(
              "existing",
              "CSC200H1",
              "",
              "",
              List.of(meetings.get(index).session()),
              "F",
              StatusFlag.NO,
              List.of(lab));
      CourseFitResult result =
          check(
              candidate,
              List.of(new SelectedSection("existing", "PRA0101")),
              List.of(candidate, existing));
      assertEquals(index == 3 ? Outcome.NEEDS_REVIEW : Outcome.FITS, result.outcome());
      assertFalse(result.diagnostics().stream().anyMatch(d -> d.reason() == Reason.TIMES_UNKNOWN));
      if (index == 3) {
        assertTrue(
            result.diagnostics().stream().anyMatch(d -> d.reason() == Reason.POSSIBLE_OVERLAP));
      }
    }
  }

  @Test
  void boundedSearchNeverCallsAnUnexaminedSpaceImpossible() throws Exception {
    List<Section> sections = new ArrayList<>();
    for (int i = 0; i < 101; i++) {
      sections.add(section("LEC" + i, 9));
      sections.add(section("TUT" + i, 9));
    }
    CourseOffering candidate = offering(sections, REQUIRED);
    CourseFitResult result = check(candidate, List.of(), List.of(candidate));
    assertEquals(Outcome.NEEDS_REVIEW, result.outcome());
    assertTrue(result.diagnostics().stream().anyMatch(d -> d.reason() == Reason.SEARCH_LIMIT));
    Thread.currentThread().interrupt();
    try {
      assertEquals(Outcome.NEEDS_REVIEW, check(candidate, List.of(), List.of(candidate)).outcome());
    } finally {
      Thread.interrupted();
    }
  }

  @Test
  void contradictoryOptionalLinkRequiresReviewAndUnverifiedSuggestionsAreRejected()
      throws Exception {
    ComponentRequirements rule =
        new ComponentRequirements(true, List.of("LEC"), List.of("TUT"), "Optional");
    CourseOffering candidate =
        offering(
            List.of(linked("LEC0101", 9, new LinkedSection("TUT", "0101")), section("TUT0101", 11)),
            rule);
    assertEquals(Outcome.NEEDS_REVIEW, check(candidate, List.of(), List.of(candidate)).outcome());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new CourseFitResult(
                Outcome.NO_FIT, List.of(new SelectedSection("candidate", "LEC0101")), List.of()));
  }

  @Test
  void exposesBothFittingTutorialsAndSignalsWhenTheListIsLimited() throws Exception {
    List<CourseOffering> catalog = fixture();
    CourseFitResult result =
        check(catalog.get(1), List.of(new SelectedSection("fit-CSC108H1", "LEC0101")), catalog);
    assertEquals(
        List.of("TUT0201", "TUT0301"),
        result.combinations().stream().map(bundle -> bundle.get(1).sectionName()).toList());
    assertTrue(result.searchComplete());
    List<Section> sections = new ArrayList<>();
    sections.add(section("LEC0101", 9));
    for (int index = 0; index < 11; index++) {
      sections.add(section("TUT" + String.format("%04d", index), 11));
    }
    CourseOffering many = offering(sections, REQUIRED);
    CourseFitResult limited = check(many, List.of(), List.of(many));
    assertEquals(10, limited.combinations().size());
    assertEquals(Outcome.FITS, limited.outcome());
    assertFalse(limited.searchComplete());
    CourseOffering ten = offering(sections.subList(0, 11), REQUIRED);
    assertTrue(check(ten, List.of(), List.of(ten)).searchComplete());
  }

  static List<CourseOffering> fixture() throws Exception {
    return new JsonCatalogLoader().load(Path.of("examples/fit-courses.json"));
  }

  static CourseOffering offering(List<Section> sections, ComponentRequirements rule) {
    return new CourseOffering(
        "candidate", "CSC148H1", "", "", List.of("20269"), "F", StatusFlag.NO, sections, rule);
  }

  static Section section(String name, int hour) {
    return linked(name, hour);
  }

  static Section linked(String name, int hour, LinkedSection... links) {
    return new Section(
        name,
        name.substring(0, 3),
        StatusFlag.NO,
        StatusFlag.NO,
        List.of(
            new MeetingTime(
                DayOfWeek.MONDAY,
                LocalTime.of(hour, 0),
                LocalTime.of(hour + 1, 0),
                "20269",
                "",
                "WEEKLY",
                "ONCE_A_WEEK")),
        List.of(links));
  }

  static CourseFitResult check(
      CourseOffering candidate, List<SelectedSection> selected, List<CourseOffering> catalog)
      throws Exception {
    return new LinkedCourseFitChecker(
            new SectionOverlapChecker(new InMemoryOfferingLookup(catalog)))
        .check(candidate, selected);
  }
}
