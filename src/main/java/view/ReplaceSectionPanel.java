package view;

import interfaceadapter.replacesection.ReplaceSectionController;
import interfaceadapter.replacesection.ReplaceSectionViewModel;
import interfaceadapter.replacesection.ReplaceSectionViewModel.OptionItem;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.TimetableViewModel.SectionItem;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/**
 * The contents of the Find Replacement dialog: pick the section that filled up, see the other
 * sections of that course ranked by fit, and replace it with one click.
 *
 * <p>It only calls the controller and shows what the presenter put in the view model.
 */
public final class ReplaceSectionPanel extends JPanel {
  private static final long serialVersionUID = 1L;

  private final transient ReplaceSectionController controller;
  private final transient ReplaceSectionViewModel viewModel;
  private final transient Runnable onReplaced;
  private final DefaultComboBoxModel<SectionItem> sectionModel = new DefaultComboBoxModel<>();
  private final JComboBox<SectionItem> sectionChooser = new JComboBox<>(sectionModel);
  private final JButton findButton = new JButton("Find options");
  private final JLabel heading = new JLabel("Choose the section that filled up.");
  private final DefaultListModel<OptionItem> optionModel = new DefaultListModel<>();
  private final JList<OptionItem> optionList = new JList<>(optionModel);
  private final JButton replaceButton = new JButton("Replace");

  /**
   * Builds the panel. Construct it on Swing's event thread.
   *
   * @param controller triggers the find and apply use cases
   * @param viewModel the options written by the presenter
   * @param timetable supplies the selected sections to choose from
   * @param onReplaced runs after a replacement, for example to close the dialog and redraw
   */
  public ReplaceSectionPanel(ReplaceSectionController controller,
      ReplaceSectionViewModel viewModel, TimetableViewModel timetable, Runnable onReplaced) {
    super(new BorderLayout(8, 8));
    this.controller = Objects.requireNonNull(controller, "controller");
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    this.onReplaced = Objects.requireNonNull(onReplaced, "onReplaced");
    setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    setPreferredSize(new Dimension(520, 320));

    for (SectionItem item : timetable.state().sections()) {
      sectionModel.addElement(item);
    }
    JPanel top = new JPanel(new BorderLayout(8, 8));
    JLabel label = new JLabel("Section that filled up:");
    label.setLabelFor(sectionChooser);
    top.add(label, BorderLayout.WEST);
    top.add(sectionChooser, BorderLayout.CENTER);
    top.add(findButton, BorderLayout.EAST);
    heading.putClientProperty("html.disable", Boolean.TRUE);
    top.add(heading, BorderLayout.SOUTH);
    add(top, BorderLayout.NORTH);

    optionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    optionList.getAccessibleContext().setAccessibleName("Replacement options");
    add(new JScrollPane(optionList), BorderLayout.CENTER);
    add(replaceButton, BorderLayout.SOUTH);

    findButton.setEnabled(sectionModel.getSize() > 0);
    replaceButton.setEnabled(false);
    findButton.addActionListener(event -> find());
    optionList.addListSelectionListener(
        event -> replaceButton.setEnabled(optionList.getSelectedValue() != null));
    replaceButton.addActionListener(event -> replaceWith(optionList.getSelectedIndex()));
  }

  /** Asks for replacement options for the chosen section and shows them. */
  void find() {
    SectionItem chosen = (SectionItem) sectionModel.getSelectedItem();
    if (chosen == null) {
      controller.find(null, null);
    } else {
      controller.find(chosen.offeringId(), chosen.sectionName());
    }
    ReplaceSectionViewModel.State state = viewModel.state();
    heading.setText(state.heading());
    optionModel.clear();
    for (OptionItem item : state.options()) {
      optionModel.addElement(item);
    }
    // Nothing is chosen for the student: Replace stays off until they click a row.
    optionList.clearSelection();
    replaceButton.setEnabled(false);
  }

  /**
   * Replaces the full section with the option at the given row.
   *
   * @param index the row in the options list
   */
  void replaceWith(int index) {
    if (index < 0 || index >= optionModel.size()) {
      return;
    }
    ReplaceSectionViewModel.State state = viewModel.state();
    controller.apply(state.offeringId(), state.fullSection(), optionModel.get(index).sectionName());
    onReplaced.run();
  }

  /**
   * Chooses which selected section filled up.
   *
   * @param index the row in the section chooser
   */
  void chooseSection(int index) {
    sectionChooser.setSelectedIndex(index);
  }

  /**
   * Clicks a row in the options list, as the student would.
   *
   * @param index the row to select
   */
  void selectOption(int index) {
    optionList.setSelectedIndex(index);
  }

  boolean replaceEnabled() {
    return replaceButton.isEnabled();
  }

  String headingText() {
    return heading.getText();
  }

  int optionCount() {
    return optionModel.size();
  }

  OptionItem option(int index) {
    return optionModel.get(index);
  }
}
