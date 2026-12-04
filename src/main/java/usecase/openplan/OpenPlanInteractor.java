package usecase.openplan;

import domain.CourseOffering;
import domain.SavedPlan;
import domain.SavedSection;
import domain.Timetable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import usecase.common.CatalogAccessException;
import usecase.plan.PlanAccessException;
import usecase.plan.PlanDataAccess;

/**
 * Replaces the active timetable with a saved plan.
 *
 * <p>The whole plan is read and checked before the timetable changes, so a broken file or an
 * unsupported version keeps the student's current plan open. Before restoring, each saved offering
 * is looked up through {@link SavedOfferingSource}, which fetches it again from the live catalogue
 * after a restart. A section the catalogue no longer has is reported as missing, and a section that
 * could not be checked (for example, offline) is reported as unchecked. Both stay in the timetable
 * with their original identifiers, and the response names them with their saved details.
 */
public final class OpenPlanInteractor implements OpenPlanInputBoundary {
  private final Timetable timetable;
  private final PlanDataAccess plans;
  private final SavedOfferingSource offerings;
  private final OpenPlanOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable shared with the other timetable use cases
   * @param plans where plans are stored
   * @param offerings finds, and if needed fetches again, each saved section's offering
   * @param output where the outcome is sent
   */
  public OpenPlanInteractor(Timetable timetable, PlanDataAccess plans,
      SavedOfferingSource offerings, OpenPlanOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.plans = Objects.requireNonNull(plans, "plans");
    this.offerings = Objects.requireNonNull(offerings, "offerings");
    this.output = Objects.requireNonNull(output, "output");
  }

  @Override
  public void execute(OpenPlanRequest request) {
    if (request == null || request.location() == null || request.location().isBlank()) {
      output.presentNoLocation();
      return;
    }

    SavedPlan plan;
    try {
      plan = plans.load(request.location());
    } catch (PlanAccessException exception) {
      output.presentOpenFailed(request.location(), exception.getMessage());
      return;
    }

    if (!plan.isSupported()) {
      output.presentUnsupportedVersion(request.location(), plan.version());
      return;
    }

    List<SavedSection> missing = new ArrayList<>();
    List<SavedSection> unchecked = new ArrayList<>();
    Map<String, Optional<CourseOffering>> found = new HashMap<>();
    for (SavedSection saved : plan.sections()) {
      String offeringId = saved.selection().offeringId();
      try {
        if (!found.containsKey(offeringId)) {
          found.put(offeringId, offerings.find(saved));
        }
      } catch (CatalogAccessException exception) {
        unchecked.add(saved);
        continue;
      }
      boolean present = found.get(offeringId)
          .flatMap(offering -> offering.findSection(saved.selection().sectionName()))
          .isPresent();
      if (!present) {
        missing.add(saved);
      }
    }

    plan.restoreInto(timetable);
    output.presentOpened(new OpenPlanResponse(request.location(), plan.sections().size(),
        plan.savedAt(), missing, unchecked));
  }
}
