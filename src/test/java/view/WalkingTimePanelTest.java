package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interfaceadapter.walkingtime.CheckWalkingTimeController;
import interfaceadapter.walkingtime.CheckWalkingTimePresenter;
import interfaceadapter.walkingtime.WalkingTimeViewModel;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.OptionalInt;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import usecase.walkingtime.CheckWalkingTimeResponse;
import usecase.walkingtime.CheckWalkingTimeResponse.ClassStop;
import usecase.walkingtime.CheckWalkingTimeResponse.Walk;
import usecase.walkingtime.CheckWalkingTimeResponse.WalkStatus;

class WalkingTimePanelTest {
  @Test
  void refreshShowsEachWalkAndEscapesCatalogueText() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          WalkingTimeViewModel model = new WalkingTimeViewModel();
          CheckWalkingTimePresenter presenter = new CheckWalkingTimePresenter(model);
          ClassStop from =
              new ClassStop("CSC207H1", "LEC0101", "BA <1130>", "BA", LocalTime.of(9, 0),
                  LocalTime.of(10, 0));
          ClassStop to =
              new ClassStop("MAT137Y1", "LEC0201", "MP 102", "MP", LocalTime.of(10, 0),
                  LocalTime.of(11, 0));
          Walk late =
              new Walk(DayOfWeek.MONDAY, from, to, 0, 10, OptionalInt.of(11),
                  OptionalInt.of(900), WalkStatus.TOO_LONG, false);
          Walk fits =
              new Walk(DayOfWeek.MONDAY, from, to, 0, 10, OptionalInt.of(3),
                  OptionalInt.of(250), WalkStatus.OK, false);
          Walk unknown =
              new Walk(DayOfWeek.TUESDAY, from, to, 0, 10, OptionalInt.empty(),
                  OptionalInt.empty(), WalkStatus.UNKNOWN_LOCATION, false);
          CheckWalkingTimeController controller =
              new CheckWalkingTimeController(
                  request ->
                      presenter.present(
                          new CheckWalkingTimeResponse(
                              request.sessionCode(), "Rule", List.of(late, fits, unknown))));
          WalkingTimePanel panel = new WalkingTimePanel(controller, model);
          BorderLayout layout = (BorderLayout) panel.getLayout();
          JLabel summary = (JLabel) layout.getLayoutComponent(BorderLayout.NORTH);
          JPanel rows =
              (JPanel)
                  ((JScrollPane) layout.getLayoutComponent(BorderLayout.CENTER))
                      .getViewport()
                      .getView();

          assertTrue(rows.getComponents().length == 0);

          panel.refresh("20269");

          assertEquals("1 walk may make you late", summary.getText());
          assertEquals(6, rows.getComponentCount());
          String first = ((JLabel) rows.getComponent(0)).getText();
          assertTrue(first.contains("BA &lt;1130&gt;"));
          assertTrue(first.contains("may be late"));
          JLabel footnote = (JLabel) layout.getLayoutComponent(BorderLayout.SOUTH);
          assertEquals("Available time: Rule.", footnote.getText());
        });
  }
}
