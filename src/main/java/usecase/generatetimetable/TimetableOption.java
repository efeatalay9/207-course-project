package usecase.generatetimetable;

import domain.CourseOffering;
import domain.MeetingOverlap;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One complete timetable and the measurements used to compare it with the other choices. */
public record TimetableOption(
    List<SelectedSection> selections,
    List<String> sections,
    List<String> conflicts,
    List<String> warnings,
    int shortGaps,
    long order) {
  // A plan with uncertain meeting times cannot claim a lower conflict count than a known plan.
  static final Comparator<TimetableOption> BEST_FIRST =
      Comparator.comparing((TimetableOption option) -> !option.warnings().isEmpty())
          .thenComparingInt(option -> option.conflicts().size())
          .thenComparingInt(option -> option.warnings().size())
          .thenComparingInt(TimetableOption::shortGaps)
          .thenComparingLong(TimetableOption::order);

  /** Makes candidate results safe to carry back to the UI thread. */
  public TimetableOption {
    selections = List.copyOf(selections);
    sections = List.copyOf(sections);
    conflicts = List.copyOf(conflicts);
    warnings = List.copyOf(warnings);
  }

  /** Prepares section labels and uncertainty once, before the search visits combinations. */
  record Slot(
      CourseOffering offering,
      Section section,
      SelectedSection key,
      String label,
      String description,
      List<String> warnings) {
    static Slot from(CourseOffering offering, Section section) {
      String label = offering.code() + " " + section.name();
      List<String> warnings = new ArrayList<>();
      boolean async =
          offering.details().asynchronousSections().contains(section.name())
              && section.meetings().isEmpty();
      if ((!async && (section.meetings().isEmpty() || section.timeToBeAnnounced() != StatusFlag.NO))
          || section.meetings().stream().anyMatch(m -> !weekly(m))) {
        warnings.add(label + " has unpublished times or a non-weekly meeting pattern.");
      }
      if (section.cancelled() == StatusFlag.UNKNOWN || offering.cancelled() == StatusFlag.UNKNOWN) {
        warnings.add(label + " has an unconfirmed cancellation status.");
      }
      if (section.linkedSections().stream()
          .anyMatch(
              link ->
                  offering.findSection(link.teachingMethod() + link.sectionNumber()).isEmpty())) {
        warnings.add(label + " links to a section missing from the catalogue.");
      }
      List<String> times =
          section.meetings().stream()
              .map(
                  m ->
                      m.day()
                          + " "
                          + m.start()
                          + "–"
                          + m.end()
                          + (m.session().isBlank() ? "" : " (" + m.session() + ")"))
              .toList();
      String description =
          label
              + " · "
              + (times.isEmpty()
                  ? (async ? "Online asynchronous" : "Time TBA")
                  : String.join(", ", times));
      return new Slot(
          offering,
          section,
          new SelectedSection(offering.id(), section.name()),
          label,
          description,
          List.copyOf(warnings));
    }
  }

  private static boolean weekly(MeetingTime meeting) {
    return !meeting.session().isBlank()
        && meeting.repetition().equals("WEEKLY")
        && meeting.repetitionPattern().equals("ONCE_A_WEEK");
  }

  static TimetableOption measure(List<Slot> chosen, long order) {
    List<String> conflicts = new ArrayList<>();
    List<String> warnings = new ArrayList<>();
    List<MeetingTime> meetings = new ArrayList<>();
    for (int i = 0; i < chosen.size(); i++) {
      Slot a = chosen.get(i);
      warnings.addAll(a.warnings());
      meetings.addAll(a.section().meetings());
      for (int j = 0; j < i; j++) {
        Slot b = chosen.get(j);
        MeetingOverlap.Kind overlap = overlap(a.section(), b.section());
        if (overlap == MeetingOverlap.Kind.CONFIRMED) {
          conflicts.add(b.label() + " and " + a.label());
        } else if (overlap == MeetingOverlap.Kind.POSSIBLE) {
          warnings.add(b.label() + " and " + a.label() + " may overlap.");
        }
      }
    }
    return new TimetableOption(
        chosen.stream().map(Slot::key).toList(),
        chosen.stream().map(Slot::description).toList(),
        conflicts,
        warnings,
        countShortGaps(meetings),
        order);
  }

  private static MeetingOverlap.Kind overlap(Section a, Section b) {
    MeetingOverlap.Kind result = MeetingOverlap.Kind.NONE;
    for (MeetingTime first : a.meetings()) {
      for (MeetingTime second : b.meetings()) {
        MeetingOverlap.Kind kind = MeetingOverlap.compare(first, second);
        if (kind == MeetingOverlap.Kind.CONFIRMED
            && a.timeToBeAnnounced() == StatusFlag.NO
            && b.timeToBeAnnounced() == StatusFlag.NO) {
          return kind;
        }
        if (kind != MeetingOverlap.Kind.NONE) {
          result = MeetingOverlap.Kind.POSSIBLE;
        }
      }
    }
    return result;
  }

  // Count breaks between occupied intervals on one day of one session. Nested classes do not
  // move the end of an occupied interval backwards. Irregular meetings have no known weekly gap.
  static int countShortGaps(List<MeetingTime> meetings) {
    List<MeetingTime> sorted =
        meetings.stream()
            .filter(TimetableOption::weekly)
            .sorted(
                Comparator.comparing(MeetingTime::session)
                    .thenComparing(MeetingTime::day)
                    .thenComparing(MeetingTime::start))
            .toList();
    MeetingTime end = null;
    int count = 0;
    for (MeetingTime next : sorted) {
      if (end != null && end.session().equals(next.session()) && end.day() == next.day()) {
        Duration gap = Duration.between(end.end(), next.start());
        if (gap.compareTo(Duration.ofMinutes(20)) >= 0
            && gap.compareTo(Duration.ofMinutes(75)) <= 0) {
          count++;
        }
        if (!next.end().isAfter(end.end())) {
          continue;
        }
      }
      end = next;
    }
    return count;
  }
}
