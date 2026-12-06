package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.SelectedSection;
import domain.Timetable;
import interfaceadapter.searchcourses.SearchCoursesPresenter;
import interfaceadapter.searchcourses.SearchCoursesViewModel;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.ViewTimetablePresenter;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.overlaps.SectionOverlapChecker;
import usecase.searchcourses.OfferingResult;
import usecase.searchcourses.SearchCoursesResponse;
import usecase.viewtimetable.ViewTimetableInteractor;
import usecase.viewtimetable.ViewTimetableRequest;

class AsynchronousSectionTest {
  @Test
  void publishedAsyncWithNoMeetingsIsConsistentAcrossSearchWarningsAndAppliedGrid()
      throws Exception {
    String json =
        """
        [{"id":"a","code":"TEST100","sections":[{"name":"LEC0101","teachMethod":"LEC",
        "tbaInd":"Y","deliveryModes":[{"mode":"ASYNC"}]}]}]
        """;
    var courses = new JsonCatalogLoader().load(new StringReader(json));
    var search = new SearchCoursesViewModel();
    new SearchCoursesPresenter(search)
        .present(
            new SearchCoursesResponse(
                SearchCoursesResponse.Outcome.SUCCESS,
                "TEST100",
                List.of(OfferingResult.from(courses.get(0)))));
    assertTrue(search.state().details().contains("No scheduled class meetings"));
    assertFalse(search.state().details().contains("Times to be announced"));
    var catalogue = new InMemoryOfferingLookup(courses);
    var key = new SelectedSection("a", "LEC0101");
    assertFalse(
        new SectionOverlapChecker(catalogue).check(List.of(key), List.of()).get(0).incomplete());
    var timetable = new Timetable();
    timetable.addSections(List.of(key));
    var grid = new TimetableViewModel();
    new ViewTimetableInteractor(timetable, catalogue, new ViewTimetablePresenter(grid))
        .execute(new ViewTimetableRequest(""));
    assertTrue(grid.state().sections().get(0).label().contains("Online asynchronous"));
    assertTrue(grid.state().blocks().isEmpty());
    assertTrue(grid.state().notes().isEmpty());
  }
}
