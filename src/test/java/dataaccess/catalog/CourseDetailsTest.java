package dataaccess.catalog;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interfaceadapter.coursedetails.ViewCourseDetailsController;
import interfaceadapter.coursedetails.ViewCourseDetailsPresenter;
import java.io.StringReader;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import usecase.coursedetails.ViewCourseDetailsInteractor;

class CourseDetailsTest {
  @Test
  void opensTheExactOfferingAndShowsCapacityAlongsideThePublishedEnrolmentInstructions()
      throws Exception {
    var courses = new JsonCatalogLoader().load(Path.of("examples/act240h1-fall-2026.json"));
    var presenter = new ViewCourseDetailsPresenter();
    var controller =
        new ViewCourseDetailsController(
            new ViewCourseDetailsInteractor(new InMemoryOfferingLookup(courses), presenter),
            presenter);
    var page = controller.open(courses.get(0).id());
    for (String needle :
        new String[] {
          "Mathematics of Investment",
          "Department of Statistical Sciences",
          "MAT135H1",
          "ACT230H1",
          "Physical and Mathematical",
          "Credit weight: 0.5",
          "Christopher Blier-Wong",
          "TUT0105 is currently blocked",
          "10 spaces · 50 enrolled · capacity 60",
          "Faculty of Arts and Science",
          "In person",
          "Weekly",
          "Waitlist: Not offered"
        }) {
      assertTrue(page.text().contains(needle), needle);
    }
    assertFalse(page.text().contains("<p>"));
    assertFalse(controller.open("missing").text().contains("ACT240"));
  }

  @Test
  void opensAnOfferingWithNoSectionsAndDistinguishesUnknownCountsFromZero() throws Exception {
    String json =
        """
        [{"id":"a","code":"TEST100","sections":[]},{"id":"b","code":"TEST100",
        "sections":[{"name":"LEC0101","teachMethod":"LEC","deliveryModes":[{"mode":"ASYNC"}]}]}]
        """;
    var courses = new JsonCatalogLoader().load(new StringReader(json));
    var presenter = new ViewCourseDetailsPresenter();
    var controller =
        new ViewCourseDetailsController(
            new ViewCourseDetailsInteractor(new InMemoryOfferingLookup(courses), presenter),
            presenter);
    assertTrue(controller.open("a").text().contains("No section information"));
    String details = controller.open("b").text();
    assertTrue(details.contains("Space count not published"));
    assertTrue(details.contains("No scheduled class meetings"));
    assertFalse(details.contains("0 spaces"));
  }
}
