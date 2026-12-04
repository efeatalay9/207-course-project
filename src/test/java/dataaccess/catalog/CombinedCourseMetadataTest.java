package dataaccess.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import domain.CourseOffering;
import interfaceadapter.overlaps.CheckSectionOverlapsPresenter;
import interfaceadapter.searchcourses.SearchCoursesPresenter;
import interfaceadapter.searchcourses.SearchCoursesViewModel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.searchcourses.OfferingResult;
import usecase.searchcourses.SearchCoursesResponse;

class CombinedCourseMetadataTest {
  @Test
  void fitRulesAndPrerequisiteEvidenceSurviveMappingPresentationAndWarningRefresh()
      throws Exception {
    JsonArray source =
        JsonParser.parseString(Files.readString(Path.of("examples/fit-courses.json")))
            .getAsJsonArray();
    JsonObject offeringJson = source.get(0).getAsJsonObject();
    JsonObject info = new JsonObject();
    info.addProperty("prerequisitesText", "At least 60% in CSC100H1");
    info.addProperty("note", "Department permission is required.");
    offeringJson.add("cmCourseInfo", info);
    CourseOffering offering = new JsonOfferingMapper().map(offeringJson);
    assertTrue(offering.requirements().verified());
    assertEquals("At least 60% in CSC100H1", offering.prerequisiteText().orElseThrow());
    assertTrue(offering.prerequisiteNotes().contains("Department permission is required."));
    SearchCoursesViewModel model = new SearchCoursesViewModel();
    new SearchCoursesPresenter(model)
        .present(
            new SearchCoursesResponse(
                SearchCoursesResponse.Outcome.SUCCESS,
                offering.code(),
                List.of(OfferingResult.from(offering))));
    new CheckSectionOverlapsPresenter(model).presentUnavailable();
    assertEquals(List.of(offering.id()), model.state().offeringIds());
    SearchCoursesViewModel.SectionChoice choice = model.state().sectionChoices().get(0);
    assertEquals(offering.code(), choice.courseCode());
    assertEquals(offering.prerequisiteText(), choice.prerequisiteText());
    assertEquals(offering.prerequisiteNotes(), choice.prerequisiteNotes());
  }
}
