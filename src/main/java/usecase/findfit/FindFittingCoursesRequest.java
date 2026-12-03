package usecase.findfit;

import domain.SelectedSection;
import java.util.List;

/** Immutable search identities and timetable snapshot captured before a background check starts. */
public record FindFittingCoursesRequest(List<String> offeringIds, List<SelectedSection> selected) {
  /** Copies both collections to isolate this check from later edits. */
  public FindFittingCoursesRequest {
    offeringIds = List.copyOf(offeringIds);
    selected = List.copyOf(selected);
  }
}
