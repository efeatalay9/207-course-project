package usecase.walkingtime;

import domain.CampusBuilding;
import domain.CourseOffering;
import domain.MeetingOverlap;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.Timetable;
import domain.WalkingRoute;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeSet;
import usecase.common.CatalogAccessException;
import usecase.viewtimetable.OfferingLookup;
import usecase.walkingtime.CheckWalkingTimeResponse.ClassStop;
import usecase.walkingtime.CheckWalkingTimeResponse.Walk;
import usecase.walkingtime.CheckWalkingTimeResponse.WalkStatus;

/**
 * Checks whether the student can walk between consecutive classes in time.
 *
 * <p>For each day of the chosen session, the interactor orders the selected meetings and pairs each
 * class with the next one that starts after it ends. Overlapping meetings are conflicts, which the
 * overlap use case reports, so they are not treated as walks. Each walk is resolved to campus
 * buildings and compared with the time that the injected {@link TransitionAllowance} allows.
 */
public final class CheckWalkingTimeInteractor implements CheckWalkingTimeInputBoundary {
  private static final Comparator<PlacedMeeting> BY_TIME =
      Comparator.comparing((PlacedMeeting placed) -> placed.meeting().start())
          .thenComparing(placed -> placed.meeting().end())
          .thenComparing(PlacedMeeting::courseCode)
          .thenComparing(PlacedMeeting::sectionName);

  private final Timetable timetable;
  private final OfferingLookup offerings;
  private final WalkingRouteGateway routes;
  private final TransitionAllowance allowance;
  private final CheckWalkingTimeOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param timetable the timetable shared with the other timetable use cases
   * @param offerings the catalogue port used to recover meeting times and campuses
   * @param routes the walking-estimate port
   * @param allowance the rule for how much time the student has between classes
   * @param output where the result is sent
   */
  public CheckWalkingTimeInteractor(
      Timetable timetable,
      OfferingLookup offerings,
      WalkingRouteGateway routes,
      TransitionAllowance allowance,
      CheckWalkingTimeOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.offerings = Objects.requireNonNull(offerings, "offerings");
    this.routes = Objects.requireNonNull(routes, "routes");
    this.allowance = Objects.requireNonNull(allowance, "allowance");
    this.output = Objects.requireNonNull(output, "output");
  }

  @Override
  public void execute(CheckWalkingTimeRequest request) {
    List<PlacedMeeting> meetings = new ArrayList<>();
    try {
      for (SelectedSection selection : timetable.selections()) {
        collect(selection, meetings);
      }
    } catch (CatalogAccessException exception) {
      output.presentFailure(exception.getMessage());
      return;
    }

    String session = chooseSession(request.sessionCode(), meetings);
    Map<DayOfWeek, List<PlacedMeeting>> byDay = new EnumMap<>(DayOfWeek.class);
    for (PlacedMeeting placed : meetings) {
      if (placed.meeting().session().equals(session)) {
        byDay.computeIfAbsent(placed.meeting().day(), day -> new ArrayList<>()).add(placed);
      }
    }

    List<Walk> walks = new ArrayList<>();
    for (Map.Entry<DayOfWeek, List<PlacedMeeting>> day : byDay.entrySet()) {
      day.getValue().sort(BY_TIME);
      walks.addAll(walksOn(day.getKey(), day.getValue()));
    }
    output.present(new CheckWalkingTimeResponse(session, allowance.description(), walks));
  }

  // Records every meeting of a selected section, with the offering's campus for building lookup.
  private void collect(SelectedSection selection, List<PlacedMeeting> meetings)
      throws CatalogAccessException {
    Optional<CourseOffering> offering = offerings.findById(selection.offeringId());
    Optional<Section> section =
        offering.flatMap(found -> found.findSection(selection.sectionName()));
    if (section.isEmpty()) {
      return;
    }
    for (MeetingTime meeting : section.get().meetings()) {
      meetings.add(
          new PlacedMeeting(
              meeting, offering.get().code(), section.get().name(), offering.get().campus()));
    }
  }

  // Keep the requested session if it has meetings; otherwise use the earliest one.
  private String chooseSession(String requested, List<PlacedMeeting> meetings) {
    TreeSet<String> sessions = new TreeSet<>();
    for (PlacedMeeting placed : meetings) {
      sessions.add(placed.meeting().session());
    }
    if (sessions.contains(requested)) {
      return requested;
    }
    return sessions.isEmpty() ? "" : sessions.first();
  }

  // Pairs each class with the next class that starts after it ends; overlaps are skipped.
  private List<Walk> walksOn(DayOfWeek day, List<PlacedMeeting> ordered) {
    List<Walk> walks = new ArrayList<>();
    // Classes the student might be leaving. More than one means the starting point depends on
    // the week, because overlapping classes that do not both meet weekly may not meet together.
    List<PlacedMeeting> starts = new ArrayList<>();
    for (PlacedMeeting next : ordered) {
      if (overlapsAny(starts, next)) {
        addOverlapping(starts, next);
      } else {
        boolean dependsOnWeek = starts.size() > 1;
        for (PlacedMeeting from : starts) {
          walks.add(walk(day, from, next, dependsOnWeek));
        }
        starts.clear();
        starts.add(next);
      }
    }
    return walks;
  }

  private static boolean overlapsAny(List<PlacedMeeting> starts, PlacedMeeting next) {
    for (PlacedMeeting start : starts) {
      if (MeetingOverlap.compare(start.meeting(), next.meeting()) != MeetingOverlap.Kind.NONE) {
        return true;
      }
    }
    return false;
  }

  // A confirmed clash keeps whichever class ends later; a possible one keeps both as starts.
  private static void addOverlapping(List<PlacedMeeting> starts, PlacedMeeting next) {
    for (int i = 0; i < starts.size(); i++) {
      PlacedMeeting start = starts.get(i);
      if (MeetingOverlap.compare(start.meeting(), next.meeting())
          == MeetingOverlap.Kind.CONFIRMED) {
        if (next.meeting().end().isAfter(start.meeting().end())) {
          starts.set(i, next);
        }
        return;
      }
    }
    starts.add(next);
  }

  private Walk walk(DayOfWeek day, PlacedMeeting from, PlacedMeeting to, boolean dependsOnWeek) {
    int gap = (int) Duration.between(from.meeting().end(), to.meeting().start()).toMinutes();
    int available = allowance.availableMinutes(from.meeting().end(), to.meeting().start());
    boolean weeksUncertain =
        dependsOnWeek || !meetsWeekly(from.meeting()) || !meetsWeekly(to.meeting());
    Optional<CampusBuilding> start = from.building();
    Optional<CampusBuilding> end = to.building();

    OptionalInt minutes = OptionalInt.empty();
    OptionalInt meters = OptionalInt.empty();
    WalkStatus status;
    if (start.isEmpty() || end.isEmpty()) {
      status = WalkStatus.UNKNOWN_LOCATION;
    } else if (!start.get().sameCampusAs(end.get())) {
      status = WalkStatus.DIFFERENT_CAMPUS;
    } else if (start.get().equals(end.get())) {
      status = WalkStatus.SAME_BUILDING;
      minutes = OptionalInt.of(0);
      meters = OptionalInt.of(0);
    } else {
      Optional<WalkingRoute> route = routes.findRoute(start.get(), end.get());
      if (route.isEmpty()) {
        status = WalkStatus.NO_ESTIMATE;
      } else {
        minutes = OptionalInt.of(route.get().minutes());
        meters = OptionalInt.of(route.get().distanceMeters());
        status = route.get().minutes() > available ? WalkStatus.TOO_LONG : WalkStatus.OK;
      }
    }
    return new Walk(
        day, from.stop(), to.stop(), gap, available, minutes, meters, status, weeksUncertain);
  }

  // Alternate-week or irregular meetings may not happen in the same week as the other class.
  private static boolean meetsWeekly(MeetingTime meeting) {
    return meeting.repetition().equals("WEEKLY")
        && meeting.repetitionPattern().equals("ONCE_A_WEEK");
  }

  // A meeting together with the course details needed to describe and locate it.
  private record PlacedMeeting(
      MeetingTime meeting, String courseCode, String sectionName, String campus) {
    Optional<CampusBuilding> building() {
      return CampusBuilding.fromLocation(campus, meeting.location());
    }

    ClassStop stop() {
      return new ClassStop(
          courseCode,
          sectionName,
          meeting.location(),
          building().map(CampusBuilding::code).orElse(""),
          meeting.start(),
          meeting.end());
    }
  }
}
