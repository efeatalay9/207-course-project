package usecase.exportplan;

import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.Timetable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import usecase.common.CatalogAccessException;
import usecase.viewtimetable.OfferingLookup;

/**
 * Exports the active timetable as repeating calendar events.
 *
 * <p>Every meeting time of every selected section becomes one event that repeats each week (or
 * every second week) from the first to the last day of its term, skipping reading week and
 * holidays. Sections with no class times, or whose term dates are unknown, are left out and
 * listed so the student knows. The interactor never changes the timetable.
 */
public final class ExportPlanInteractor implements ExportPlanInputBoundary {
  private static final String EVERY_SECOND_WEEK = "BI_WEEKLY";

  private final Timetable timetable;
  private final OfferingLookup offerings;
  private final TermDatesLookup terms;
  private final CalendarWriter writer;
  private final ExportPlanOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable shared with the other timetable use cases
   * @param offerings the catalogue port used to find each section's meeting times
   * @param terms finds when each term's classes start and end
   * @param writer writes the calendar file
   * @param output where the outcome is sent
   */
  public ExportPlanInteractor(Timetable timetable, OfferingLookup offerings,
      TermDatesLookup terms, CalendarWriter writer, ExportPlanOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.offerings = Objects.requireNonNull(offerings, "offerings");
    this.terms = Objects.requireNonNull(terms, "terms");
    this.writer = Objects.requireNonNull(writer, "writer");
    this.output = Objects.requireNonNull(output, "output");
  }

  @Override
  public void execute(ExportPlanRequest request) {
    if (request == null || request.location() == null || request.location().isBlank()) {
      output.presentNoLocation();
      return;
    }
    List<SelectedSection> selections = timetable.selections();
    if (selections.isEmpty()) {
      output.presentNothingToExport();
      return;
    }

    List<CalendarEvent> events = new ArrayList<>();
    List<String> skipped = new ArrayList<>();
    for (SelectedSection selection : selections) {
      addEvents(selection, events, skipped);
    }
    if (events.isEmpty()) {
      output.presentNoClassTimes(skipped);
      return;
    }

    try {
      writer.write(request.location(), events);
    } catch (CalendarExportException exception) {
      output.presentExportFailed(request.location(), exception.getMessage());
      return;
    }
    output.presentExported(new ExportPlanResponse(request.location(), events.size(), skipped));
  }

  // Adds one event per meeting time and term; notes the section if nothing could be added.
  private void addEvents(SelectedSection selection, List<CalendarEvent> events,
      List<String> skipped) {
    Optional<CourseOffering> offering = find(selection.offeringId());
    Optional<Section> section = offering.flatMap(o -> o.findSection(selection.sectionName()));
    if (section.isEmpty()) {
      skipped.add(selection.offeringId() + " " + selection.sectionName()
          + " (not found in the catalogue)");
      return;
    }
    String title = offering.get().code() + " " + selection.sectionName();
    int before = events.size();
    for (MeetingTime meeting : section.get().meetings()) {
      for (String session : sessionsOf(meeting, offering.get())) {
        terms.forSession(session)
            .flatMap(term -> toEvent(title, offering.get().title(), meeting, term))
            .ifPresent(events::add);
      }
    }
    if (events.size() == before) {
      skipped.add(title + " (no class times with known term dates)");
    }
  }

  // A catalogue problem leaves the section out instead of stopping the whole export.
  private Optional<CourseOffering> find(String offeringId) {
    try {
      return offerings.findById(offeringId);
    } catch (CatalogAccessException exception) {
      return Optional.empty();
    }
  }

  // A meeting normally names its own session; if not, it runs in every session of the offering.
  private static List<String> sessionsOf(MeetingTime meeting, CourseOffering offering) {
    return meeting.session().isBlank() ? offering.sessions() : List.of(meeting.session());
  }

  private static Optional<CalendarEvent> toEvent(String title, String description,
      MeetingTime meeting, TermDates term) {
    LocalDate first = term.firstDay().with(TemporalAdjusters.nextOrSame(meeting.day()));
    if (first.isAfter(term.lastDay())) {
      return Optional.empty();
    }
    int interval = EVERY_SECOND_WEEK.equals(meeting.repetition()) ? 2 : 1;
    List<LocalDate> skippedDates = new ArrayList<>();
    for (LocalDate day : term.noClassDays()) {
      boolean inRange = !day.isBefore(first) && !day.isAfter(term.lastDay());
      if (inRange && day.getDayOfWeek() == meeting.day()
          && ChronoUnit.WEEKS.between(first, day) % interval == 0) {
        skippedDates.add(day);
      }
    }
    return Optional.of(new CalendarEvent(title, meeting.location(), description, first,
        meeting.start(), meeting.end(), term.lastDay(), interval, skippedDates));
  }
}
