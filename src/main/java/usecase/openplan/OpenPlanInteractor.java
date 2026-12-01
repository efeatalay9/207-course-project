package usecase.openplan;

import domain.SavedPlan;
import domain.Timetable;
import java.util.Objects;
import usecase.plan.PlanAccessException;
import usecase.plan.PlanDataAccess;

/**
 * Replaces the active timetable with a saved plan.
 *
 * <p>The whole plan is read and checked before the timetable changes, so a broken file or an
 * unsupported version keeps the student's current plan open.
 */
public final class OpenPlanInteractor implements OpenPlanInputBoundary {
  private final Timetable timetable;
  private final PlanDataAccess plans;
  private final OpenPlanOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable shared with the other timetable use cases
   * @param plans where plans are stored
   * @param output where the outcome is sent
   */
  public OpenPlanInteractor(
      Timetable timetable, PlanDataAccess plans, OpenPlanOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.plans = Objects.requireNonNull(plans, "plans");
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

    plan.restoreInto(timetable);
    output.presentOpened(
        new OpenPlanResponse(request.location(), plan.selections().size(), plan.savedAt()));
  }
}
