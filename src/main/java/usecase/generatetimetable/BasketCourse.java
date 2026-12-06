package usecase.generatetimetable;

import java.util.List;

/** One chosen offering and the component types the student wants to schedule. */
public record BasketCourse(String offeringId, List<String> methods) {
  /** Keeps the request independent of subsequent changes to the basket. */
  public BasketCourse {
    methods = List.copyOf(methods);
  }
}
