package usecase.coursedetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.CourseOffering;
import domain.StatusFlag;
import interfaceadapter.coursedetails.ViewCourseDetailsPresenter;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import usecase.common.CatalogAccessException;

class ViewCourseDetailsInteractorTest {
  @Test
  void displaysOlderOfferingDataAndClearsItWhenTheCatalogueBecomesUnavailable() {
    var original =
        new CourseOffering(
            "old",
            "CSC200H1",
            "Sample",
            "St. George",
            List.of("20269"),
            "F",
            StatusFlag.NO,
            List.of(),
            Optional.of("CSC100H1"),
            List.of("Ask the department."));
    var presenter = new ViewCourseDetailsPresenter();
    var interactor =
        new ViewCourseDetailsInteractor(
            id -> {
              if (id.equals(original.id())) {
                return Optional.of(original);
              }
              throw new CatalogAccessException("Catalogue offline", null);
            },
            presenter);
    interactor.execute("old");
    assertEquals("old", presenter.page().id());
    assertTrue(presenter.page().text().contains("CSC100H1"));
    assertTrue(presenter.page().text().contains("Ask the department."));
    interactor.execute("uncached");
    assertEquals("", presenter.page().id());
    assertTrue(presenter.page().text().contains("could not be loaded"));
    interactor.execute(null);
    assertTrue(presenter.page().text().contains("Choose a course"));
  }
}
