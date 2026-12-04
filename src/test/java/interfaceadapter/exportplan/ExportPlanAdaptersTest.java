package interfaceadapter.exportplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import interfaceadapter.viewtimetable.TimetableViewModel;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.exportplan.ExportPlanRequest;
import usecase.exportplan.ExportPlanResponse;

class ExportPlanAdaptersTest {
  private final TimetableViewModel model = new TimetableViewModel();
  private final ExportPlanPresenter presenter = new ExportPlanPresenter(model);

  @Test
  void controllerSendsTheChosenFile() {
    List<ExportPlanRequest> requests = new ArrayList<>();
    new ExportPlanController(requests::add).export("/home/me/fall.ics");

    assertEquals(List.of(new ExportPlanRequest("/home/me/fall.ics")), requests);
    assertThrows(NullPointerException.class, () -> new ExportPlanController(null));
  }

  @Test
  void exportedMessageCountsClassTimes() {
    presenter.presentExported(new ExportPlanResponse("/home/me/fall.ics", 3, List.of()));
    assertEquals("Exported 3 class times to fall.ics. Import it into Google or Apple Calendar.",
        model.status());

    presenter.presentExported(new ExportPlanResponse("one.ics", 1,
        List.of("MAT137Y1 LEC0101 (not found in the catalogue)")));
    assertEquals("Exported 1 class time to one.ics. Import it into Google or Apple Calendar."
        + " Left out: MAT137Y1 LEC0101 (not found in the catalogue).", model.status());
  }

  @Test
  void otherOutcomesExplainWhatToDo() {
    presenter.presentNothingToExport();
    assertEquals("Add at least one section before exporting to a calendar.", model.status());

    presenter.presentNoClassTimes(List.of("A", "B"));
    assertEquals("Nothing to export. None of your sections has class times with known term "
        + "dates: A, B.", model.status());

    presenter.presentNoLocation();
    assertEquals("Choose a file name before exporting.", model.status());

    presenter.presentExportFailed("C:\\plans\\fall.ics", "The file could not be written.");
    assertEquals("Could not export to fall.ics. The file could not be written.", model.status());

    assertThrows(NullPointerException.class, () -> new ExportPlanPresenter(null));
  }
}
