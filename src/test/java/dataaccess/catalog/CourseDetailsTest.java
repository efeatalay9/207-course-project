package dataaccess.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import domain.CourseDetails.Field;
import interfaceadapter.coursedetails.ViewCourseDetailsController;
import interfaceadapter.coursedetails.ViewCourseDetailsPresenter;
import java.io.StringReader;
import java.nio.file.Files;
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
          "Room in WB: Room not published. Check ACORN.",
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

  @Test
  void displaysPublishedBuildingsAndLinksAndDoesNotAdvertiseClosedSectionsAsOpen()
      throws Exception {
    String chemistry = openArchived("CHM327H1").text();
    assertTrue(chemistry.contains("Linked sections: LEC0101"));
    assertTrue(chemistry.contains("Room in SK: Room not published. Check ACORN."));
    assertTrue(chemistry.contains("Room: Room not published. Check ACORN."));
    JsonObject biology = archivedOffering("BIO203H5");
    var mapped = new JsonCatalogLoader().load(new StringReader("[" + biology + "]")).get(0);
    assertTrue(
        mapped
            .details()
            .sections()
            .get("TUT0103")
            .contains(new Field("Availability", "Closed to enrolment · 0 enrolled · capacity 24")));
  }

  @Test
  void retainsLinkedInstructionsAndHonoursPublishedRoomsAndOnlineMeetings() throws Exception {
    String json =
        """
        [{"id":"z","code":"TEST","cmCourseInfo":{"prerequisitesText":"MAT100",
          "note":"Read <a href='https://example.edu/form'>the form</a> &amp; apply."},
          "notes":[{"name":"Course Note","type":"COURSE","content":"One &ndash; two"}],
          "sections":[{"name":"LEC1","teachMethod":"LEC","openLimitInd":"N",
            "currentEnrolment":3,"maxEnrolment":4,"deliveryModes":[{"mode":"INPER"}],
            "meetingTimes":[{"start":{"day":1,"millisofday":3600000},
              "end":{"day":1,"millisofday":7200000},
              "building":{"buildingCode":"BA","buildingRoomNumber":"123",
                "buildingRoomSuffix":"A"}}]},
            {"name":"TUT1","teachMethod":"TUT","deliveryModes":[{"mode":"SYNC"}],
             "meetingTimes":[{"start":{"day":1,"millisofday":3600000},
              "end":{"day":1,"millisofday":7200000}}]}]}]
        """;
    var course = new JsonCatalogLoader().load(new StringReader(json)).get(0);
    assertTrue(
        course
            .details()
            .course()
            .contains(
                new Field("Calendar note", "Read the form (https://example.edu/form) & apply.")));
    assertTrue(course.details().course().contains(new Field("Course Note", "One – two")));
    var presenter = new ViewCourseDetailsPresenter();
    new ViewCourseDetailsInteractor(
            new InMemoryOfferingLookup(java.util.List.of(course)), presenter)
        .execute(course.id());
    String text = presenter.page().text();
    assertTrue(text.contains("BA 123A"));
    assertTrue(text.contains("1 space · 3 enrolled · capacity 4"));
    assertFalse(text.contains("Room not published"));
    assertEquals(1, text.split("One – two", -1).length - 1);
  }

  private static JsonObject archivedOffering(String code) throws Exception {
    Path cases = Path.of("reference/timetable-data/catalogue-edge-cases.json");
    try (var reader = Files.newBufferedReader(cases)) {
      return JsonParser.parseReader(reader)
          .getAsJsonObject()
          .getAsJsonArray("offerings")
          .asList()
          .stream()
          .map(value -> value.getAsJsonObject())
          .filter(offering -> code.equals(offering.get("code").getAsString()))
          .findFirst()
          .orElseThrow();
    }
  }

  private static ViewCourseDetailsPresenter.Page openArchived(String code) throws Exception {
    var course =
        new JsonCatalogLoader().load(new StringReader("[" + archivedOffering(code) + "]")).get(0);
    var presenter = new ViewCourseDetailsPresenter();
    new ViewCourseDetailsInteractor(
            new InMemoryOfferingLookup(java.util.List.of(course)), presenter)
        .execute(course.id());
    return presenter.page();
  }
}
