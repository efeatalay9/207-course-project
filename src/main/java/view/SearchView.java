package view;

import interfaceadapter.addcombination.AddCombinationController;
import interfaceadapter.addsection.AddSectionController;
import interfaceadapter.checkprerequisites.CheckPrerequisitesController;
import interfaceadapter.checkprerequisites.CheckPrerequisitesViewModel;
import interfaceadapter.choosetimetable.ChooseTimetableController;
import interfaceadapter.coursedetails.ViewCourseDetailsController;
import interfaceadapter.findfit.FindFittingCoursesController;
import interfaceadapter.findfit.FindFittingCoursesViewModel;
import interfaceadapter.generatetimetable.GenerateTimetablesController;
import interfaceadapter.overlaps.CheckSectionOverlapsController;
import interfaceadapter.searchcourses.SearchCoursesController;
import interfaceadapter.searchcourses.SearchCoursesViewModel;
import interfaceadapter.searchcourses.SearchCoursesViewModel.SectionChoice;
import interfaceadapter.suggestcoursecodes.SuggestCourseCodesController;
import interfaceadapter.suggestcoursecodes.SuggestCourseCodesViewModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Displays course search results and lets students add sections to the weekly timetable. */
public final class SearchView {
  private final SearchCoursesController controller;
  private final AddSectionController addSectionController;
  private final SearchCoursesViewModel viewModel;
  private final CourseCodeDropdown dropdown;
  private final JFrame frame = new JFrame("Course search — CSC207");
  private final CatOverlay cats =
      new CatOverlay(frame.getLayeredPane(), java.nio.file.Path.of("cats"));
  private final JTextField codeField = new JTextField(22);
  private final JButton searchButton = new JButton("Search");
  private final JComboBox<FilterChoice> sessionPicker = new JComboBox<>();
  private final JComboBox<FilterChoice> divisionPicker = new JComboBox<>();
  private final boolean live;
  private final JComboBox<FilterChoice> offeringPicker = new JComboBox<>();
  private final JButton addCourse = new JButton("Add to basket");
  private final JButton plannerButton = new JButton("Course basket (0)");
  private final JButton detailsButton = new JButton("View full course details");
  private ViewCourseDetailsController detailsController;
  private final JPanel offeringActions = new JPanel(new FlowLayout(FlowLayout.LEADING, 5, 0));
  private final JLabel heading = new JLabel();
  private final JTextArea results = new JTextArea();
  private final WeeklyTimetablePanel timetablePanel;
  private final DefaultListModel<SectionChoice> sectionChoices = new DefaultListModel<>();
  private final JList<SectionChoice> sectionList = new SectionChoiceList(sectionChoices);
  private boolean searching;
  private final JPanel fitContainer = new JPanel(new BorderLayout());
  private CourseFitPanel fitPanel;
  private List<String> currentOfferingIds = List.of();
  private CheckSectionOverlapsController overlaps;
  private CheckPrerequisitesController prerequisiteController;
  private boolean bundledSnapshot;
  private CheckPrerequisitesViewModel prerequisiteModel;
  private String prerequisiteHistory = "";
  private boolean prerequisiteHistoryComplete;

  /**
   * Creates an offline search window on Swing's event dispatch thread.
   *
   * @param controller starts exact-code searches
   * @param viewModel provides the formatted search results
   * @param suggestions requests autocomplete suggestions
   * @param suggestionsModel provides the suggested course codes
   * @param sourceDescription identifies the loaded catalogue
   * @param addSectionController handles the selected section
   * @param timetablePanel displays the active timetable
   */
  public SearchView(
      SearchCoursesController controller,
      SearchCoursesViewModel viewModel,
      SuggestCourseCodesController suggestions,
      SuggestCourseCodesViewModel suggestionsModel,
      String sourceDescription,
      AddSectionController addSectionController,
      WeeklyTimetablePanel timetablePanel) {
    this(
        controller,
        viewModel,
        suggestions,
        suggestionsModel,
        sourceDescription,
        addSectionController,
        timetablePanel,
        null);
  }

  /**
   * Creates a search window on Swing's event dispatch thread for the selected catalogue source.
   *
   * @param controller starts exact-code searches
   * @param viewModel provides the formatted search results
   * @param suggestions requests autocomplete suggestions
   * @param suggestionsModel provides the suggested course codes
   * @param sourceDescription identifies the catalogue
   * @param addSectionController handles the selected section
   * @param timetablePanel displays the active timetable
   * @param filters available term and division choices, or null for offline search
   */
  public SearchView(
      SearchCoursesController controller,
      SearchCoursesViewModel viewModel,
      SuggestCourseCodesController suggestions,
      SuggestCourseCodesViewModel suggestionsModel,
      String sourceDescription,
      AddSectionController addSectionController,
      WeeklyTimetablePanel timetablePanel,
      Filters filters) {
    if (!SwingUtilities.isEventDispatchThread()) {
      throw new IllegalStateException("Create the search view on Swing's event thread.");
    }
    this.controller = controller;
    this.addSectionController = addSectionController;
    this.timetablePanel = timetablePanel;
    this.viewModel = viewModel;
    live = filters != null;
    dropdown =
        new CourseCodeDropdown(
            codeField, suggestions, suggestionsModel, this::search, live ? this::selection : null);
    JPanel content = new JPanel(new BorderLayout(12, 12));
    content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
    content.add(searchControls(sourceDescription, filters), BorderLayout.NORTH);
    content.add(resultPanel(), BorderLayout.CENTER);
    frame.setContentPane(content);
    frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    frame.setMinimumSize(new Dimension(800, 600));
    frame.setSize(1200, 900);
    frame.setLocationRelativeTo(null);
    if (live) {
      filterChanged();
    } else {
      render();
    }
  }

  /** Connects the details action to the same catalogue used for searching. */
  public void setCourseDetailsController(ViewCourseDetailsController controller) {
    detailsController = controller;
    detailsButton.addActionListener(
        event -> {
          FilterChoice choice = (FilterChoice) offeringPicker.getSelectedItem();
          if (choice != null) {
            var page = detailsController.open(choice.code());
            TimetablePlannerPanel.showDetails(frame, page.title(), page.text());
          }
        });
  }

  /** Opens course planning for this window and refreshes the weekly grid after Apply. */
  public void setPlanningControllers(
      GenerateTimetablesController generate, ChooseTimetableController choose) {
    offeringActions.add(addCourse);
    offeringActions.add(plannerButton);
    addCourse.addActionListener(
        event -> {
          FilterChoice offering = (FilterChoice) offeringPicker.getSelectedItem();
          if (offering != null
              && TimetablePlannerPanel.editOffering(
                  frame, offering.code(), offering.label(), generate, detailsController)) {
            plannerButton.setText("Course basket (" + generate.entries().size() + ")");
          }
        });
    plannerButton.addActionListener(
        event -> {
          var panel =
              new TimetablePlannerPanel(
                  generate, choose, detailsController, timetablePanel::selectionsReplaced);
          try {
            JOptionPane.showOptionDialog(
                frame,
                panel,
                "Generate and choose a timetable",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                new String[] {"Close"},
                "Close");
          } finally {
            panel.cancel();
            plannerButton.setText("Course basket (" + generate.entries().size() + ")");
          }
        });
  }

  /** Connects optional overlap warnings after the composition root creates the search window. */
  public void setOverlapController(CheckSectionOverlapsController overlaps) {
    this.overlaps = overlaps;
    timetablePanel.setOnSelectionsChanged(this::refreshSelectionFeedback);
    refreshOverlapWarnings();
  }

  /** Adds the independent fit display without replacing existing per-section warnings. */
  public void setFitController(
      FindFittingCoursesController fit,
      FindFittingCoursesViewModel fitModel,
      AddCombinationController addCombination) {
    fitPanel =
        new CourseFitPanel(
            fit,
            fitModel,
            this::showSection,
            addCombination,
            () -> {
              timetablePanel.refresh();
              refreshSelectionFeedback();
            });
    fitContainer.add(fitPanel, BorderLayout.CENTER);
    frame.addWindowListener(
        new java.awt.event.WindowAdapter() {
          @Override
          public void windowClosed(java.awt.event.WindowEvent event) {
            fitPanel.refresh(List.of());
          }
        });
    refreshSelectionFeedback();
    fitContainer.revalidate();
  }

  // Showing a recommendation only selects its row; the separate Add action changes the timetable.
  private void showSection(String offeringId, String sectionName) {
    for (int index = 0; index < sectionChoices.size(); index++) {
      SectionChoice choice = sectionChoices.get(index);
      if (choice.offeringId().equals(offeringId) && choice.sectionName().equals(sectionName)) {
        sectionList.setSelectedIndex(index);
        sectionList.ensureIndexIsVisible(index);
        sectionList.requestFocusInWindow();
        return;
      }
    }
  }

  /**
   * Refreshes both independent checks after selections change, including future Open Plan wiring.
   */
  public void refreshSelectionFeedback() {
    refreshOverlapWarnings();
    if (fitPanel != null) {
      fitPanel.refresh(currentOfferingIds);
    }
  }

  /** Connects the prerequisite checker and its display model to this view. */
  public void setPrerequisiteChecker(
      CheckPrerequisitesController controller,
      CheckPrerequisitesViewModel model,
      boolean bundledSnapshot) {
    this.prerequisiteController = controller;
    this.prerequisiteModel = model;
    this.bundledSnapshot = bundledSnapshot;
  }

  /** Opens the window and focuses the first control needed for a search. */
  public void show() {
    frame.setVisible(true);
    if (live) {
      sessionPicker.requestFocusInWindow();
    } else {
      codeField.requestFocusInWindow();
    }
  }

  // Enter accepts a highlighted suggestion; the button searches the code currently in the field.
  private JPanel searchControls(String sourceDescription, Filters filters) {
    JPanel panel = new JPanel(new BorderLayout(8, 8));
    JLabel title = new JLabel("Find course offerings");
    title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
    panel.add(title, BorderLayout.NORTH);
    JPanel controls = new JPanel(new BorderLayout(8, 0));
    JLabel codeLabel = new JLabel("Course code:");
    codeLabel.setLabelFor(codeField);
    controls.add(codeLabel, BorderLayout.WEST);
    controls.add(codeField, BorderLayout.CENTER);
    controls.add(searchButton, BorderLayout.EAST);
    codeField.setToolTipText(
        "Start typing a course code, for example CSC; choose a suggestion or enter a full code");
    searchButton.setToolTipText("Search for the full course code currently entered");
    searchButton.addActionListener(event -> search());
    codeField.addActionListener(event -> dropdown.submit());
    frame.getRootPane().setDefaultButton(searchButton);
    JPanel form = new JPanel(new BorderLayout(8, 8));
    if (live) {
      form.add(filterControls(filters), BorderLayout.NORTH);
    }
    form.add(controls, BorderLayout.CENTER);
    panel.add(form, BorderLayout.CENTER);
    // A text area treats arbitrary filenames as text, never as Swing HTML.
    String sourceNote =
        live
            ? "Choose a term and division before searching. Use ACORN to enrol."
            : "Catalogue snapshot — enrolment is not live.";
    JTextArea source = new JTextArea(sourceDescription + "\n" + sourceNote);
    source.setEditable(false);
    source.setFocusable(false);
    source.setLineWrap(true);
    source.setWrapStyleWord(true);
    source.setBackground(panel.getBackground());
    source.setFont(codeLabel.getFont());
    panel.add(source, BorderLayout.SOUTH);
    return panel;
  }

  private JPanel filterControls(Filters filters) {
    JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    addFilter(panel, "Term:", sessionPicker, "Choose a term", filters.sessions());
    addFilter(panel, "Division:", divisionPicker, "Choose a division", filters.divisions());
    return panel;
  }

  private void addFilter(
      JPanel panel,
      String labelText,
      JComboBox<FilterChoice> picker,
      String placeholder,
      List<FilterChoice> choices) {
    JLabel label = new JLabel(labelText);
    label.setLabelFor(picker);
    picker.addItem(new FilterChoice("", placeholder));
    for (FilterChoice choice : choices) {
      picker.addItem(choice);
    }
    picker.addActionListener(event -> filterChanged());
    panel.add(label);
    panel.add(picker);
  }

  private Selection selection() {
    return new Selection(
        sessionPicker.getItemAt(sessionPicker.getSelectedIndex()).code(),
        divisionPicker.getItemAt(divisionPicker.getSelectedIndex()).code());
  }

  private void filterChanged() {
    dropdown.dismiss();
    boolean complete = selection().complete();
    codeField.setEnabled(complete);
    searchButton.setEnabled(complete);
    if (complete) {
      showStatus(
          "Ready to search", "Enter a full course code or type three characters for suggestions.");
    } else {
      showStatus(
          "Choose a term and division", "Course results are fetched after both are selected.");
    }
  }

  // Read-only, selectable text lets testers copy results; scrolling handles large offerings.
  private JPanel resultPanel() {
    heading.setFont(heading.getFont().deriveFont(Font.BOLD, 16f));
    JPanel top = new JPanel(new BorderLayout(0, 4));
    top.add(heading, BorderLayout.NORTH);
    JLabel offeringLabel = new JLabel("Offering:");
    offeringLabel.setLabelFor(offeringPicker);
    offeringActions.add(offeringLabel);
    offeringActions.add(offeringPicker);
    offeringActions.add(detailsButton);
    top.add(offeringActions, BorderLayout.CENTER);
    JPanel panel = new JPanel(new BorderLayout(8, 8));
    panel.add(top, BorderLayout.NORTH);
    results.setEditable(false);
    results.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
    results.setLineWrap(true);
    results.setWrapStyleWord(true);
    results.setMargin(new java.awt.Insets(12, 12, 12, 12));
    results.getAccessibleContext().setAccessibleName("Course search results");
    sectionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

    JScrollPane sectionScroll = new JScrollPane(sectionList);

    JButton addButton = new JButton("Add to Timetable");
    addButton.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent event) {
            addSelectedSection();
          }
        });

    JPanel sectionsPanel = new JPanel(new BorderLayout(8, 8));
    sectionsPanel.setBorder(BorderFactory.createTitledBorder("Sections"));
    sectionsPanel.add(sectionScroll, BorderLayout.CENTER);
    JButton prerequisiteButton = new JButton("Check Prerequisites");
    prerequisiteButton.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent event) {
            checkSelectedOfferingPrerequisites();
          }
        });

    JPanel sectionActions = new JPanel(new GridLayout(1, 2, 8, 0));
    sectionActions.add(addButton);
    sectionActions.add(prerequisiteButton);
    sectionsPanel.add(sectionActions, BorderLayout.SOUTH);

    JSplitPane split =
        new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(results), sectionsPanel);
    split.setResizeWeight(0.65);
    // Search results on top, the weekly timetable below; the divider can be dragged.
    JPanel searchArea = new JPanel(new BorderLayout(8, 8));
    searchArea.add(fitContainer, BorderLayout.NORTH);
    searchArea.add(split, BorderLayout.CENTER);
    JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, searchArea, timetablePanel);
    vertical.setResizeWeight(0.6);
    panel.add(vertical, BorderLayout.CENTER);

    return panel;
  }

  private void addSelectedSection() {
    SectionChoice selected = sectionList.getSelectedValue();
    if (selected == null) {
      addSectionController.addSection(null, null);
    } else {
      addSectionController.addSection(selected.offeringId(), selected.sectionName());
    }
    timetablePanel.refresh();
    refreshSelectionFeedback();
  }

  private void checkSelectedOfferingPrerequisites() {
    SectionChoice selected = sectionList.getSelectedValue();
    if (selected == null) {
      JOptionPane.showMessageDialog(frame, "Select a section for the offering you want to check.");
      return;
    }

    if (prerequisiteController == null) {
      JOptionPane.showMessageDialog(frame, "Prerequisite rules are unavailable.");
      return;
    }

    JTextArea historyField = new JTextArea(5, 24);
    historyField.setText(prerequisiteHistory);
    JCheckBox completeHistory = new JCheckBox("This is my complete course history");
    completeHistory.setSelected(prerequisiteHistoryComplete);

    JPanel form = new JPanel(new BorderLayout(0, 8));
    form.add(new JLabel("One course per line, e.g. CSC148H1, 60"), BorderLayout.NORTH);
    form.add(new JScrollPane(historyField), BorderLayout.CENTER);
    form.add(completeHistory, BorderLayout.SOUTH);

    Set<String> completedCourses = new HashSet<>();
    Map<String, Double> grades = new HashMap<>();

    while (true) {
      int choice =
          JOptionPane.showConfirmDialog(
              frame,
              form,
              "Check prerequisites for " + selected.courseCode(),
              JOptionPane.OK_CANCEL_OPTION);
      if (choice != JOptionPane.OK_OPTION) {
        return;
      }

      completedCourses.clear();
      grades.clear();
      String error = "";

      for (String line : historyField.getText().split("\\R")) {
        if (line.isBlank()) {
          continue;
        }

        String[] parts = line.split(",", -1);
        String courseCode = parts[0].trim().toUpperCase(java.util.Locale.ROOT);

        if (parts.length > 2 || courseCode.isEmpty()) {
          error = "Enter one course and grade per line, e.g. CSC148H1, 60.";
          break;
        }
        if (parts.length == 1 || parts[1].isBlank()) {
          error = "Enter a grade for " + courseCode + ".";
          break;
        }
        if (!completedCourses.add(courseCode)) {
          error = "Enter each course once. Duplicate: " + courseCode;
          break;
        }

        try {
          double grade = Double.parseDouble(parts[1].trim());
          if (!Double.isFinite(grade) || grade < 0 || grade > 100) {
            error = "Enter a grade between 0 and 100 for " + courseCode + ".";
            break;
          }
          grades.put(courseCode, grade);
        } catch (NumberFormatException exception) {
          error = "Enter a numeric grade for " + courseCode + ".";
          break;
        }
      }

      if (error.isEmpty()) {
        break;
      }

      JOptionPane.showMessageDialog(frame, error);
    }

    prerequisiteHistory = historyField.getText();
    prerequisiteHistoryComplete = completeHistory.isSelected();

    prerequisiteController.check(
        selected.offeringId(),
        selected.courseCode(),
        completedCourses,
        grades,
        completeHistory.isSelected(),
        bundledSnapshot,
        selected.prerequisiteText(),
        selected.prerequisiteNotes());

    JTextArea result =
        new JTextArea(
            prerequisiteModel.statusText()
                + "\n\n"
                + prerequisiteModel.publishedRequirement()
                + "\n\n"
                + prerequisiteModel.explanation(),
            8,
            42);
    result.setEditable(false);
    result.setLineWrap(true);
    result.setWrapStyleWord(true);
    JOptionPane.showMessageDialog(
        frame, new JScrollPane(result), "Prerequisite result", JOptionPane.INFORMATION_MESSAGE);
  }

  private void search() {
    dropdown.dismiss();
    String code = codeField.getText();
    if ("show cat".equalsIgnoreCase(code.strip())) {
      cats.showRandom();
      return;
    }
    if (!live) {
      controller.search(code);
      render();
      return;
    }
    Selection selected = selection();
    if (searching || !selected.complete()) {
      return;
    }
    setSearching(true);
    showStatus(
        "Searching the Timetable Builder", "Getting course offerings for the selected filters…");
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.search(code, selected.session(), selected.division());
        return null;
      }

      @Override
      protected void done() {
        try {
          get();
          render();
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
          showStatus("Search interrupted", "Try searching again.");
        } catch (ExecutionException exception) {
          showStatus("Search unavailable", "Try searching again.");
        } finally {
          setSearching(false);
        }
      }
    }.execute();
  }

  private void setSearching(boolean active) {
    searching = active;
    codeField.setEnabled(!active);
    searchButton.setEnabled(!active);
    sessionPicker.setEnabled(!active);
    divisionPicker.setEnabled(!active);
  }

  private void showStatus(String title, String detail) {
    currentOfferingIds = List.of();
    refreshOfferingPicker();
    heading.setText(title);
    results.setText(detail);
    results.setCaretPosition(0);
    sectionChoices.clear();
    if (fitPanel != null) {
      fitPanel.refresh(List.of());
    }
  }

  // Replace old results completely so errors and empty searches never show stale courses.
  private void render() {
    currentOfferingIds = viewModel.state().offeringIds();
    refreshOfferingPicker();
    // Disable HTML parsing of user-supplied query text in the heading.
    heading.putClientProperty("html.disable", Boolean.TRUE);
    heading.setText(viewModel.state().heading());
    results.setText(viewModel.state().details());
    results.setCaretPosition(0);
    sectionChoices.clear();

    for (SectionChoice choice : viewModel.state().sectionChoices()) {
      sectionChoices.addElement(choice);
    }
    refreshSelectionFeedback();
  }

  private void refreshOfferingPicker() {
    offeringPicker.removeAllItems();
    for (String id : currentOfferingIds) {
      offeringPicker.addItem(
          new FilterChoice(id, viewModel.state().offeringLabels().getOrDefault(id, id)));
    }
    detailsButton.setEnabled(!currentOfferingIds.isEmpty());
    addCourse.setEnabled(!currentOfferingIds.isEmpty());
  }

  // Current adapters resolve offering IDs from local memory. No HTTP request is made here.
  // Refresh against the latest selections after search completion, addition, or removal.
  private void refreshOverlapWarnings() {
    if (overlaps == null || sectionChoices.isEmpty()) {
      return;
    }
    SectionChoice selected = sectionList.getSelectedValue();
    overlaps.check(java.util.Collections.list(sectionChoices.elements()));
    sectionChoices.clear();
    for (SectionChoice choice : viewModel.state().sectionChoices()) {
      sectionChoices.addElement(choice);
      if (selected != null
          && selected.offeringId().equals(choice.offeringId())
          && selected.sectionName().equals(choice.sectionName())) {
        sectionList.setSelectedValue(choice, true);
      }
    }
  }

  /** A visible filter label with the corresponding source code. */
  public record FilterChoice(String code, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

  /** Options for the two required live catalogue filters. */
  public record Filters(List<FilterChoice> sessions, List<FilterChoice> divisions) {}

  record Selection(String session, String division) {
    boolean complete() {
      return !session.isBlank() && !division.isBlank();
    }
  }
}
