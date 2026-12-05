package usecase.walkingtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import domain.CampusBuilding;
import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.StatusFlag;
import domain.Timetable;
import domain.WalkingRoute;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;
import usecase.viewtimetable.OfferingLookup;
import usecase.walkingtime.CheckWalkingTimeResponse.Walk;
import usecase.walkingtime.CheckWalkingTimeResponse.WalkStatus;

// Fictional St. George buildings: AA-BB is a 9 minute walk and AA-CC an 11 minute walk.
class CheckWalkingTimeInteractorTest {
  private static final String CAMPUS = "St. George";
  private static final String FALL = "20269";
  private static final String WINTER = "20271";

  private final AtomicReference<CheckWalkingTimeResponse> result = new AtomicReference<>();
  private final AtomicReference<String> failure = new AtomicReference<>();
  private final CheckWalkingTimeOutputBoundary output =
      new CheckWalkingTimeOutputBoundary() {
        @Override
        public void present(CheckWalkingTimeResponse response) {
          result.set(response);
        }

        @Override
        public void presentFailure(String message) {
          failure.set(message);
        }
      };
  private final WalkingRouteGateway routes =
      (from, to) -> {
        String pair = from.code() + to.code();
        if (pair.equals("AABB") || pair.equals("BBAA")) {
          return Optional.of(new WalkingRoute(from, to, 9, 700));
        }
        if (pair.equals("AACC") || pair.equals("CCAA")) {
          return Optional.of(new WalkingRoute(from, to, 11, 900));
        }
        return Optional.empty();
      };
  private final List<CourseOffering> offerings = new ArrayList<>();
  private Timetable timetable;

  @BeforeEach
  void setUp() {
    timetable = new Timetable();
  }

  private static MeetingTime weekly(DayOfWeek day, int start, int end, String location) {
    return new MeetingTime(
        day,
        LocalTime.of(start, 0),
        LocalTime.of(end, 0),
        FALL,
        location,
        "WEEKLY",
        "ONCE_A_WEEK");
  }

  // Adds a one-section course to the catalogue and to the timetable.
  private void take(String code, String campus, MeetingTime... meetings) {
    Section section =
        new Section(
            "LEC0101", "LEC", StatusFlag.NO, StatusFlag.NO, List.of(meetings), List.of());
    String id = code.toLowerCase();
    offerings.add(
        new CourseOffering(
            id, code, code + " title", campus, List.of(FALL), "F", StatusFlag.NO,
            List.of(section)));
    timetable.addSection(id, "LEC0101");
  }

  private CheckWalkingTimeResponse check(String session) {
    return check(session, new TenMinuteStartAllowance());
  }

  private CheckWalkingTimeResponse check(String session, TransitionAllowance allowance) {
    new CheckWalkingTimeInteractor(
            timetable, new InMemoryOfferingLookup(offerings), routes, allowance, output)
        .execute(new CheckWalkingTimeRequest(session));
    assertNull(failure.get());
    return result.get();
  }

  @Test
  void nineMinuteWalkFitsButElevenMinuteWalkIsFlagged() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "BB 202"));
    take("CCC100H1", CAMPUS, weekly(DayOfWeek.TUESDAY, 9, 10, "AA 101"));
    take("DDD100H1", CAMPUS, weekly(DayOfWeek.TUESDAY, 10, 11, "CC 303"));

    CheckWalkingTimeResponse response = check("");

    assertEquals(FALL, response.sessionCode());
    assertEquals(2, response.walks().size());
    Walk monday = response.walks().get(0);
    assertEquals(DayOfWeek.MONDAY, monday.day());
    assertEquals(0, monday.gapMinutes());
    assertEquals(10, monday.availableMinutes());
    assertEquals(OptionalInt.of(9), monday.walkMinutes());
    assertEquals(OptionalInt.of(700), monday.distanceMeters());
    assertEquals(WalkStatus.OK, monday.status());
    assertEquals("AA", monday.from().buildingCode());
    assertEquals("BB 202", monday.to().location());
    Walk tuesday = response.walks().get(1);
    assertEquals(OptionalInt.of(11), tuesday.walkMinutes());
    assertEquals(WalkStatus.TOO_LONG, tuesday.status());
    assertTrue(response.hasLongWalk());
  }

  @Test
  void unknownBuildingGetsNoInventedEstimate() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "ONLINE"));
    take("CCC100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 11, 12, "BB 202"));

    List<Walk> walks = check("").walks();

    assertEquals(WalkStatus.UNKNOWN_LOCATION, walks.get(0).status());
    assertEquals(OptionalInt.empty(), walks.get(0).walkMinutes());
    assertEquals("", walks.get(0).to().buildingCode());
    assertEquals(WalkStatus.UNKNOWN_LOCATION, walks.get(1).status());
  }

  @Test
  void pairWithoutEstimateIsNotGuessed() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "BB 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "CC 101"));

    Walk walk = check("").walks().get(0);

    assertEquals(WalkStatus.NO_ESTIMATE, walk.status());
    assertEquals(OptionalInt.empty(), walk.distanceMeters());
  }

  @Test
  void sameBuildingNeedsNoWalk() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "AA 205"));

    Walk walk = check("").walks().get(0);

    assertEquals(WalkStatus.SAME_BUILDING, walk.status());
    assertEquals(OptionalInt.of(0), walk.walkMinutes());
    assertFalse(check("").hasLongWalk());
  }

  @Test
  void differentCampusesAreNotWalkingEstimates() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H5", "University of Toronto at Mississauga",
        weekly(DayOfWeek.MONDAY, 12, 13, "AA 101"));

    Walk walk = check("").walks().get(0);

    assertEquals(WalkStatus.DIFFERENT_CAMPUS, walk.status());
    assertEquals(120, walk.gapMinutes());
    assertEquals(130, walk.availableMinutes());
  }

  @Test
  void overlappingClassIsSkippedAndTheLaterEndIsUsed() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 11, "BB 101"));
    take("CCC100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 11, 12, "AA 101"));

    List<Walk> walks = check("").walks();

    assertEquals(1, walks.size());
    assertEquals("BBB100H1", walks.get(0).from().courseCode());
    assertEquals("CCC100H1", walks.get(0).to().courseCode());
  }

  @Test
  void overlapThatEndsEarlierKeepsThePreviousClass() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 12, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "BB 101"));
    take("CCC100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 12, 13, "BB 101"));

    List<Walk> walks = check("").walks();

    assertEquals(1, walks.size());
    assertEquals("AAA100H1", walks.get(0).from().courseCode());
  }

  @Test
  void irregularMeetingMarksTheWalkAsUncertain() {
    MeetingTime alternate =
        new MeetingTime(
            DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), FALL, "BB 1",
            "WEEKLY", "EVERY_OTHER_WEEK");
    MeetingTime once =
        new MeetingTime(
            DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(12, 0), FALL, "AA 1",
            "ONCE", "");
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, alternate);
    take("CCC100H1", CAMPUS, once);
    take("DDD100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 12, 13, "AA 101"));

    List<Walk> walks = check("").walks();

    assertEquals(3, walks.size());
    assertTrue(walks.get(0).weeksUncertain());
    assertTrue(walks.get(1).weeksUncertain());
    assertTrue(walks.get(2).weeksUncertain());
  }

  @Test
  void alternatingLabKeepsTheWalkFromTheWeeklyClass() {
    MeetingTime lab =
        new MeetingTime(
            DayOfWeek.MONDAY, LocalTime.of(9, 30), LocalTime.of(10, 30), FALL, "BB 1",
            "WEEKLY", "EVERY_OTHER_WEEK");
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, lab);
    take("CCC100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 11, 12, "CC 101"));

    List<Walk> walks = check("").walks();

    assertEquals(2, walks.size());
    assertEquals("AAA100H1", walks.get(0).from().courseCode());
    assertEquals("BBB100H1", walks.get(1).from().courseCode());
    for (Walk walk : walks) {
      assertEquals("CCC100H1", walk.to().courseCode());
      assertTrue(walk.weeksUncertain());
    }
  }

  @Test
  void weeklyWalkIsCertain() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "BB 202"));

    assertFalse(check("").walks().get(0).weeksUncertain());
  }

  @Test
  void requestedSessionIsUsedAndUnknownSessionFallsBackToEarliest() {
    MeetingTime winter =
        new MeetingTime(
            DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0), WINTER, "AA 1",
            "WEEKLY", "ONCE_A_WEEK");
    MeetingTime winterNext =
        new MeetingTime(
            DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), WINTER, "CC 1",
            "WEEKLY", "ONCE_A_WEEK");
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, winter, winterNext);

    CheckWalkingTimeResponse winterResponse = check(WINTER);
    assertEquals(WINTER, winterResponse.sessionCode());
    assertEquals(1, winterResponse.walks().size());
    assertEquals(WalkStatus.TOO_LONG, winterResponse.walks().get(0).status());

    CheckWalkingTimeResponse fallback = check("20999");
    assertEquals(FALL, fallback.sessionCode());
    assertTrue(fallback.walks().isEmpty());
  }

  @Test
  void exactGapRuleCanBeSwappedIn() {
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "BB 202"));

    CheckWalkingTimeResponse response = check("", new ExactGapAllowance());

    assertEquals(0, response.walks().get(0).availableMinutes());
    assertEquals(WalkStatus.TOO_LONG, response.walks().get(0).status());
    assertEquals(new ExactGapAllowance().description(), response.allowanceDescription());
  }

  @Test
  void emptyTimetableHasNoWalks() {
    CheckWalkingTimeResponse response = check(null);

    assertEquals("", response.sessionCode());
    assertTrue(response.walks().isEmpty());
    assertFalse(response.hasLongWalk());
  }

  @Test
  void selectionMissingFromCatalogueIsIgnored() {
    timetable.addSection("gone", "LEC0101");
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));

    assertTrue(check("").walks().isEmpty());
  }

  @Test
  void catalogueFailureIsPresentedWithoutWalks() {
    timetable.addSection("x", "LEC0101");
    OfferingLookup broken =
        id -> {
          throw new CatalogAccessException("Catalogue offline.", null);
        };
    new CheckWalkingTimeInteractor(
            timetable, broken, routes, new TenMinuteStartAllowance(), output)
        .execute(new CheckWalkingTimeRequest(FALL));

    assertEquals("Catalogue offline.", failure.get());
    assertNull(result.get());
  }

  @Test
  void constructorRejectsMissingCollaborators() {
    OfferingLookup lookup = new InMemoryOfferingLookup(offerings);
    TransitionAllowance allowance = new TenMinuteStartAllowance();
    assertThrows(
        NullPointerException.class,
        () -> new CheckWalkingTimeInteractor(null, lookup, routes, allowance, output));
    assertThrows(
        NullPointerException.class,
        () -> new CheckWalkingTimeInteractor(timetable, lookup, routes, allowance, null));
  }

  @Test
  void routesAreLookedUpBetweenBuildingsOnTheClassCampus() {
    List<CampusBuilding> asked = new ArrayList<>();
    WalkingRouteGateway recording =
        (from, to) -> {
          asked.add(from);
          asked.add(to);
          return Optional.empty();
        };
    take("AAA100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 9, 10, "AA 101"));
    take("BBB100H1", CAMPUS, weekly(DayOfWeek.MONDAY, 10, 11, "BB 202"));
    new CheckWalkingTimeInteractor(
            timetable,
            new InMemoryOfferingLookup(offerings),
            recording,
            new TenMinuteStartAllowance(),
            output)
        .execute(new CheckWalkingTimeRequest(""));

    assertEquals(
        List.of(new CampusBuilding(CAMPUS, "AA"), new CampusBuilding(CAMPUS, "BB")), asked);
  }
}
