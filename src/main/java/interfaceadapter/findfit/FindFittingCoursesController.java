package interfaceadapter.findfit;

import domain.Timetable;
import java.util.List;
import java.util.Objects;
import usecase.findfit.FindFittingCoursesInputBoundary;
import usecase.findfit.FindFittingCoursesOutputBoundary;
import usecase.findfit.FindFittingCoursesRequest;
import usecase.findfit.FindFittingCoursesResponse;

/** Captures immutable work and publishes it only if the search and timetable are still current. */
public final class FindFittingCoursesController {
  private final Timetable timetable;
  private final FindFittingCoursesInputBoundary input;
  private final FindFittingCoursesOutputBoundary output;
  private long generation;

  /** Connects the active timetable and replaceable use-case/presentation boundaries. */
  public FindFittingCoursesController(
      Timetable timetable,
      FindFittingCoursesInputBoundary input,
      FindFittingCoursesOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable);
    this.input = Objects.requireNonNull(input);
    this.output = Objects.requireNonNull(output);
  }

  /** Captures selections on their owning thread, before a background worker starts. */
  public PreparedCheck prepare(List<String> offeringIds) {
    return new PreparedCheck(
        ++generation, new FindFittingCoursesRequest(offeringIds, timetable.selections()));
  }

  /** Invalidates pending work when a search, scope, or feature setting changes. */
  public void invalidate() {
    generation++;
  }

  /** One background computation with a guarded, owner-thread publication step. */
  public final class PreparedCheck {
    private final long ticket;
    private final FindFittingCoursesRequest request;
    private FindFittingCoursesResponse response;

    private PreparedCheck(long ticket, FindFittingCoursesRequest request) {
      this.ticket = ticket;
      this.request = request;
    }

    /** Runs only immutable use-case work; no UI state is changed here. */
    public void compute() {
      response = input.execute(request);
    }

    /** Publishes on the owning thread after joining the worker; stale work is discarded. */
    public boolean publish() {
      if (response == null
          || ticket != generation
          || !request.selected().equals(timetable.selections())) {
        return false;
      }
      output.present(response);
      return true;
    }
  }
}
