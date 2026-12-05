package interfaceadapter.exportplan;

import java.util.Objects;
import usecase.exportplan.ExportPlanInputBoundary;
import usecase.exportplan.ExportPlanRequest;

/** Turns an Export to Calendar action in the view into an export request. */
public final class ExportPlanController {
  private final ExportPlanInputBoundary useCase;

  /**
   * Creates the controller.
   *
   * @param useCase the export-plan input boundary
   */
  public ExportPlanController(ExportPlanInputBoundary useCase) {
    this.useCase = Objects.requireNonNull(useCase, "useCase");
  }

  /**
   * Requests that the active timetable be exported.
   *
   * @param location the file the student chose
   */
  public void export(String location) {
    useCase.execute(new ExportPlanRequest(location));
  }
}
