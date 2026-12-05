package usecase.exportplan;

import java.util.List;

/**
 * Describes a calendar file that was written.
 *
 * @param location where the file was written
 * @param eventCount how many repeating class times the file holds
 * @param skipped sections left out of the file, each with a short reason
 */
public record ExportPlanResponse(String location, int eventCount, List<String> skipped) {
  /** Takes a read-only copy of the skipped sections. */
  public ExportPlanResponse {
    skipped = List.copyOf(skipped);
  }
}
