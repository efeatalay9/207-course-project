package usecase.replacesection;

import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import domain.Timetable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import usecase.common.CatalogAccessException;
import usecase.overlaps.SectionOverlapCheck;
import usecase.overlaps.SectionOverlapResult;
import usecase.replacesection.FindReplacementsResponse.Meeting;
import usecase.replacesection.FindReplacementsResponse.Option;
import usecase.viewtimetable.OfferingLookup;

/**
 * Lists the other sections of the same course and type that could replace one that filled up.
 *
 * <p>Clash detection is delegated to the team's {@link SectionOverlapCheck}, so this interactor
 * only decides which sections are candidates and how to rank them. It never changes the
 * timetable; applying a replacement is a separate use case.
 */
public final class FindReplacementsInteractor implements FindReplacementsInputBoundary {
  private static final Comparator<Option> BEST_FIRST =
      Comparator.comparing((Option option) -> !option.fits())
          .thenComparingInt(option -> option.clashesWith().size())
          .thenComparing(Option::timesUnknown)
          .thenComparing(Option::sectionName);

  private final Timetable timetable;
  private final OfferingLookup offerings;
  private final SectionOverlapCheck overlapCheck;
  private final FindReplacementsOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable
   * @param offerings the catalogue port used to find the other sections
   * @param overlapCheck the shared check that finds clashes with selected sections
   * @param output where the result is sent
   */
  public FindReplacementsInteractor(Timetable timetable, OfferingLookup offerings,
      SectionOverlapCheck overlapCheck, FindReplacementsOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.offerings = Objects.requireNonNull(offerings, "offerings");
    this.overlapCheck = Objects.requireNonNull(overlapCheck, "overlapCheck");
    this.output = Objects.requireNonNull(output, "output");
  }

  @Override
  public void execute(FindReplacementsRequest request) {
    if (request == null || request.offeringId() == null || request.sectionName() == null
        || !timetable.contains(request.offeringId(), request.sectionName())) {
      output.presentNotSelected(request == null || request.sectionName() == null
          ? "" : request.sectionName());
      return;
    }

    try {
      Optional<CourseOffering> offering = offerings.findById(request.offeringId());
      Optional<Section> full = offering.flatMap(found -> found.findSection(request.sectionName()));
      if (offering.isEmpty() || full.isEmpty()) {
        output.presentNoAlternatives(offering.map(CourseOffering::code).orElse(""),
            request.sectionName());
        return;
      }

      List<Section> candidates = candidates(offering.get(), full.get());
      if (candidates.isEmpty()) {
        output.presentNoAlternatives(offering.get().code(), request.sectionName());
        return;
      }

      SelectedSection fullSelection =
          new SelectedSection(request.offeringId(), request.sectionName());
      List<SelectedSection> others = new ArrayList<>(timetable.selections());
      others.remove(fullSelection);
      List<SelectedSection> candidateIds = new ArrayList<>();
      for (Section candidate : candidates) {
        candidateIds.add(new SelectedSection(request.offeringId(), candidate.name()));
      }

      Map<SelectedSection, SectionOverlapResult> results = new HashMap<>();
      for (SectionOverlapResult result : overlapCheck.check(candidateIds, others)) {
        results.put(result.candidate(), result);
      }
      List<Option> options = new ArrayList<>();
      for (int i = 0; i < candidates.size(); i++) {
        SectionOverlapResult result = results.getOrDefault(candidateIds.get(i),
            new SectionOverlapResult(candidateIds.get(i), List.of(), true));
        options.add(option(candidates.get(i), result));
      }
      options.sort(BEST_FIRST);
      output.presentOptions(new FindReplacementsResponse(request.offeringId(),
          offering.get().code(), request.sectionName(), options));
    } catch (CatalogAccessException exception) {
      output.presentFailure(exception.getMessage());
    }
  }

  // Same teaching method (a tutorial for a tutorial), not cancelled, and not already selected.
  private List<Section> candidates(CourseOffering offering, Section full) {
    List<Section> result = new ArrayList<>();
    for (Section section : offering.sections()) {
      if (section.teachingMethod().equals(full.teachingMethod())
          && !section.name().equals(full.name())
          && section.cancelled() != StatusFlag.YES
          && !timetable.contains(offering.id(), section.name())) {
        result.add(section);
      }
    }
    return result;
  }

  private static Option option(Section section, SectionOverlapResult result) {
    List<Meeting> meetings = new ArrayList<>();
    for (MeetingTime meeting : section.meetings()) {
      meetings.add(new Meeting(meeting.day(), meeting.start(), meeting.end()));
    }
    Set<String> clashes = new LinkedHashSet<>();
    for (SectionOverlapResult.Conflict conflict : result.conflicts()) {
      clashes.add(conflict.existingCourseCode() + " " + conflict.existingSection().sectionName());
    }
    return new Option(section.name(), meetings, List.copyOf(clashes), result.incomplete());
  }
}
