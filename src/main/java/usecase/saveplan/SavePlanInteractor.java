package usecase.saveplan;

import domain.CourseOffering;
import domain.SavedPlan;
import domain.SavedSection;
import domain.SelectedSection;
import domain.Timetable;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import usecase.common.CatalogAccessException;
import usecase.common.CatalogueScope;
import usecase.plan.CatalogueScopeLookup;
import usecase.plan.PlanAccessException;
import usecase.plan.PlanDataAccess;
import usecase.viewtimetable.OfferingLookup;

/**
 * Saves a snapshot of the active timetable so the student can reopen it after a restart.
 *
 * <p>Each section is saved with its course code, title, term, and the live catalogue scope that
 * found it, so Open Plan can fetch it again after a restart and can name it if it disappears. The
 * interactor never changes the timetable, so a failed save leaves the active plan exactly as it
 * was.
 */
public final class SavePlanInteractor implements SavePlanInputBoundary {
  private final Timetable timetable;
  private final PlanDataAccess plans;
  private final OfferingLookup offerings;
  private final CatalogueScopeLookup scopes;
  private final SavePlanOutputBoundary output;
  private final Clock clock;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable shared with the other timetable use cases
   * @param plans where plans are stored
   * @param offerings the catalogue port used to copy each section's course details
   * @param scopes which live catalogue search found each offering
   * @param output where the outcome is sent
   * @param clock supplies the save time
   */
  public SavePlanInteractor(Timetable timetable, PlanDataAccess plans, OfferingLookup offerings,
      CatalogueScopeLookup scopes, SavePlanOutputBoundary output, Clock clock) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.plans = Objects.requireNonNull(plans, "plans");
    this.offerings = Objects.requireNonNull(offerings, "offerings");
    this.scopes = Objects.requireNonNull(scopes, "scopes");
    this.output = Objects.requireNonNull(output, "output");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public void execute(SavePlanRequest request) {
    if (request == null || request.location() == null || request.location().isBlank()) {
      output.presentNoLocation();
      return;
    }

    List<SelectedSection> selections = timetable.selections();
    if (selections.isEmpty()) {
      output.presentNothingToSave();
      return;
    }
    List<SavedSection> sections = new ArrayList<>();
    for (SelectedSection selection : selections) {
      sections.add(describe(selection));
    }
    SavedPlan plan = new SavedPlan(SavedPlan.CURRENT_VERSION, clock.instant(), sections);

    try {
      plans.save(request.location(), plan);
    } catch (PlanAccessException exception) {
      output.presentSaveFailed(request.location(), exception.getMessage());
      return;
    }
    output.presentSaved(
        new SavePlanResponse(request.location(), plan.selections().size(), plan.savedAt()));
  }

  // Copies the details that help find or name the section later. Unknown details stay empty,
  // so a catalogue problem never stops the student from saving.
  private SavedSection describe(SelectedSection selection) {
    Optional<CourseOffering> offering;
    try {
      offering = offerings.findById(selection.offeringId());
    } catch (CatalogAccessException exception) {
      offering = Optional.empty();
    }
    Optional<CatalogueScope> scope = scopes.scopeOf(selection.offeringId());
    return new SavedSection(selection,
        offering.map(CourseOffering::code).orElse(""),
        offering.map(CourseOffering::title).orElse(""),
        offering.map(CourseOffering::termDesignation).orElse(""),
        scope.map(CatalogueScope::session).orElse(""),
        scope.map(CatalogueScope::division).orElse(""));
  }
}
