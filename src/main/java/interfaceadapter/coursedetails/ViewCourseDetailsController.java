package interfaceadapter.coursedetails;

import usecase.coursedetails.ViewCourseDetailsInputBoundary;

/** Opens a detail page by the offering ID selected in the view. */
public record ViewCourseDetailsController(
    ViewCourseDetailsInputBoundary input, ViewCourseDetailsPresenter presenter) {
  /** Loads the current page, including failures, on each request. */
  public ViewCourseDetailsPresenter.Page open(String offeringId) {
    input.execute(offeringId);
    return presenter.page();
  }
}
