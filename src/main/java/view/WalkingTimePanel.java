package view;

import interfaceadapter.walkingtime.CheckWalkingTimeController;
import interfaceadapter.walkingtime.WalkingTimeViewModel;
import interfaceadapter.walkingtime.WalkingTimeViewModel.Level;
import interfaceadapter.walkingtime.WalkingTimeViewModel.Row;
import interfaceadapter.walkingtime.WalkingTimeViewModel.State;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Lists the walks between consecutive classes and highlights the ones that may make the student
 * late. Call {@link #refresh(String)} whenever the timetable or the shown session changes.
 */
public final class WalkingTimePanel extends JPanel {
  private static final Color WARNING = new Color(0xB3261E);
  private static final Color OK = new Color(0x1E6B34);
  private static final Color INFO = new Color(0x5F6368);

  private final CheckWalkingTimeController controller;
  private final WalkingTimeViewModel viewModel;
  private final JLabel summary = new JLabel();
  private final JPanel rows = new JPanel();
  private final JLabel footnote = new JLabel();

  /**
   * Creates the panel.
   *
   * @param controller sends "check my walks" requests to the use case
   * @param viewModel the state the presenter fills in
   */
  public WalkingTimePanel(CheckWalkingTimeController controller, WalkingTimeViewModel viewModel) {
    super(new BorderLayout(0, 6));
    this.controller = Objects.requireNonNull(controller, "controller");
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    setBorder(BorderFactory.createTitledBorder("Walking time between classes"));
    summary.setFont(summary.getFont().deriveFont(Font.BOLD));
    rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
    footnote.setFont(footnote.getFont().deriveFont(Font.PLAIN, 11f));
    footnote.setForeground(INFO);
    add(summary, BorderLayout.NORTH);
    add(new JScrollPane(rows), BorderLayout.CENTER);
    add(footnote, BorderLayout.SOUTH);
    render(viewModel.state());
  }

  /**
   * Checks the walks for a session and redraws the panel.
   *
   * @param sessionCode the session shown on the timetable, or empty for the earliest one
   */
  public void refresh(String sessionCode) {
    controller.check(sessionCode);
    render(viewModel.state());
  }

  private void render(State state) {
    summary.setText(state.summary());
    summary.setForeground(state.hasWarning() ? WARNING : getForeground());
    rows.removeAll();
    for (Row row : state.rows()) {
      rows.add(rowLabel(row));
      rows.add(Box.createVerticalStrut(4));
    }
    footnote.setText(state.footnote());
    revalidate();
    repaint();
  }

  private static JLabel rowLabel(Row row) {
    JLabel label =
        new JLabel(
            "<html><b>"
                + escape(row.day())
                + "</b> "
                + escape(row.title())
                + "<br>"
                + escape(row.detail())
                + "</html>");
    label.setForeground(colour(row.level()));
    label.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
    return label;
  }

  private static Color colour(Level level) {
    return switch (level) {
      case WARNING -> WARNING;
      case OK -> OK;
      default -> INFO;
    };
  }

  // Catalogue text goes into HTML labels, so markup characters must not be interpreted.
  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
