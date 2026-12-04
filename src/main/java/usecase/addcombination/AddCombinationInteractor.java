package usecase.addcombination;

import domain.CourseOffering;
import domain.SelectedSection;
import domain.Timetable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import usecase.addcombination.AddCombinationResponse.Outcome;
import usecase.common.CatalogAccessException;
import usecase.findfit.CourseFitCheck;
import usecase.findfit.CourseFitResult;
import usecase.viewtimetable.OfferingLookup;

/**
 * Revalidates exactly the chosen bundle and commits it as one UI action. Existing selections are
 * fixed; no sections are removed, silently substituted, or partly added after a failed check.
 */
public final class AddCombinationInteractor implements AddCombinationInputBoundary {
  private final Timetable timetable;
  private final OfferingLookup offerings;
  private final CourseFitCheck checker;
  private final AddCombinationOutputBoundary output;

  /** Connects active state, catalogue and checking ports, and the outcome presenter. */
  public AddCombinationInteractor(
      Timetable timetable,
      OfferingLookup offerings,
      CourseFitCheck checker,
      AddCombinationOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable);
    this.offerings = Objects.requireNonNull(offerings);
    this.checker = Objects.requireNonNull(checker);
    this.output = Objects.requireNonNull(output);
  }

  @Override
  public void execute(AddCombinationRequest request) {
    output.present(add(request));
  }

  private AddCombinationResponse add(AddCombinationRequest request) {
    if (request == null || request.sections().isEmpty()) {
      return failure(Outcome.INVALID_COMBINATION);
    }
    List<SelectedSection> requested = request.sections();
    String offeringId = requested.get(0).offeringId();
    if (offeringId.isBlank()
        || requested.stream()
            .anyMatch(section ->
                !section.offeringId().equals(offeringId) || section.sectionName().isBlank())
        || new LinkedHashSet<>(requested).size() != requested.size()) {
      return failure(Outcome.INVALID_COMBINATION);
    }
    try {
      CourseOffering offering = offerings.findById(offeringId).orElse(null);
      if (offering == null) {
        return failure(Outcome.CATALOGUE_UNAVAILABLE);
      }
      if (requested.stream()
          .anyMatch(section -> offering.findSection(section.sectionName()).isEmpty())) {
        return failure(Outcome.INVALID_COMBINATION);
      }
      Set<SelectedSection> pinned = new LinkedHashSet<>(timetable.selections());
      pinned.addAll(requested);
      // Pin every requested component so rechecking cannot choose a different tutorial or lecture.
      CourseFitResult checked = checker.check(offering, List.copyOf(pinned));
      if (checked.outcome() != CourseFitResult.Outcome.FITS) {
        return failure(Outcome.NO_LONGER_FITS);
      }
      Set<SelectedSection> expected = new LinkedHashSet<>();
      pinned.stream()
          .filter(section -> section.offeringId().equals(offeringId))
          .forEach(expected::add);
      boolean complete =
          checked.combinations().stream()
              .anyMatch(bundle -> new LinkedHashSet<>(bundle).equals(expected));
      if (!complete) {
        return failure(Outcome.INVALID_COMBINATION);
      }
      int added = timetable.addSections(requested);
      return new AddCombinationResponse(
          added == 0 ? Outcome.ALREADY_SELECTED : Outcome.ADDED, added);
    } catch (CatalogAccessException exception) {
      return failure(Outcome.CATALOGUE_UNAVAILABLE);
    }
  }

  private AddCombinationResponse failure(Outcome outcome) {
    return new AddCombinationResponse(outcome, 0);
  }
}
