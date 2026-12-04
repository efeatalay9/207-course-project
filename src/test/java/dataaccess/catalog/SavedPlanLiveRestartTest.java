package dataaccess.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dataaccess.plan.CatalogueOfferingSource;
import dataaccess.plan.JsonPlanFileDataAccess;
import dataaccess.plan.ScopeRecordingCourseCatalog;
import domain.Timetable;
import interfaceadapter.openplan.OpenPlanPresenter;
import interfaceadapter.saveplan.SavePlanPresenter;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.ViewTimetablePresenter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import usecase.common.CatalogueScope;
import usecase.openplan.OpenPlanInteractor;
import usecase.openplan.OpenPlanRequest;
import usecase.saveplan.SavePlanInteractor;
import usecase.saveplan.SavePlanRequest;
import usecase.viewtimetable.ViewTimetableInteractor;
import usecase.viewtimetable.ViewTimetableRequest;

/**
 * Save with one live catalogue, then open with a brand-new one, as after an app restart.
 *
 * <p>The live service is replaced by a fixed answer built from examples/overlap-courses.json.
 */
class SavedPlanLiveRestartTest {
  private static final CatalogueScope FALL_ARTS = new CatalogueScope("20269", "ARTSC");
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-03T20:00:00Z"), ZoneOffset.UTC);

  @TempDir
  Path folder;

  private final List<String> searchedCodes = new ArrayList<>();
  private boolean offline;

  @Test
  void openedPlanShowsMeetingBlocksInFreshLiveCatalogue() throws Exception {
    String plan = saveCsc108Lecture();

    TtbCourseCatalog fresh = new TtbCourseCatalog(this::answer);
    ScopeRecordingCourseCatalog freshSearch = new ScopeRecordingCourseCatalog(fresh);
    Timetable timetable = new Timetable();
    TimetableViewModel model = new TimetableViewModel();
    new OpenPlanInteractor(timetable, new JsonPlanFileDataAccess(),
        new CatalogueOfferingSource(fresh, freshSearch),
        new OpenPlanPresenter(model, ZoneOffset.UTC)).execute(new OpenPlanRequest(plan));
    new ViewTimetableInteractor(timetable, fresh, new ViewTimetablePresenter(model))
        .execute(new ViewTimetableRequest(null));

    assertEquals("Opened plan.json with 1 section, saved Dec 3, 2026 at 8:00 PM.",
        model.status());
    assertEquals(1, model.state().blocks().size(), "The 09:00-10:00 block is drawn");
    assertEquals("CSC108H1", model.state().blocks().get(0).courseCode());
    assertEquals(List.of("CSC108H1", "CSC108H1"), searchedCodes, "No manual search needed");
    assertEquals(FALL_ARTS, freshSearch.scopeOf("overlap-CSC108H1").orElseThrow(),
        "Saving again keeps the scope");
  }

  @Test
  void openingWhileOfflineSaysTheSectionCouldNotBeChecked() throws Exception {
    String plan = saveCsc108Lecture();
    offline = true;

    TtbCourseCatalog fresh = new TtbCourseCatalog(this::answer);
    Timetable timetable = new Timetable();
    TimetableViewModel model = new TimetableViewModel();
    new OpenPlanInteractor(timetable, new JsonPlanFileDataAccess(),
        new CatalogueOfferingSource(fresh, new ScopeRecordingCourseCatalog(fresh)),
        new OpenPlanPresenter(model, ZoneOffset.UTC)).execute(new OpenPlanRequest(plan));

    assertTrue(model.status().contains("Could not reach the catalogue to load CSC108H1 F LEC0101"),
        model.status());
    assertEquals(1, timetable.selections().size(), "The section is kept for later");
  }

  // Searches, saves, and returns the plan file, all with the first catalogue.
  private String saveCsc108Lecture() throws Exception {
    TtbCourseCatalog first = new TtbCourseCatalog(this::answer);
    ScopeRecordingCourseCatalog search = new ScopeRecordingCourseCatalog(first);
    search.findByCode("CSC108H1", FALL_ARTS);
    Timetable timetable = new Timetable();
    timetable.addSection("overlap-CSC108H1", "LEC0101");
    String plan = folder.resolve("plan.json").toString();
    new SavePlanInteractor(timetable, new JsonPlanFileDataAccess(), first, search,
        new SavePlanPresenter(new TimetableViewModel()), CLOCK)
        .execute(new SavePlanRequest(plan));
    return plan;
  }

  private TtbCourseCatalog.Response answer(java.net.URI uri, String body) throws IOException {
    if (offline) {
      throw new IOException("network is down");
    }
    String code = JsonParser.parseString(body).getAsJsonObject()
        .getAsJsonObject("courseCodeAndTitleProps").get("courseCode").getAsString();
    searchedCodes.add(code);
    JsonArray courses = new JsonArray();
    for (JsonElement course : JsonParser.parseString(
        Files.readString(Path.of("examples/overlap-courses.json"))).getAsJsonArray()) {
      if (course.getAsJsonObject().get("code").getAsString().equals(code)) {
        courses.add(course);
      }
    }
    return new TtbCourseCatalog.Response(200, "{\"status\":[{\"code\":0}],\"payload\":"
        + "{\"pageableCourse\":{\"page\":1,\"total\":" + courses.size() + ",\"courses\":"
        + courses + "}}}");
  }
}
