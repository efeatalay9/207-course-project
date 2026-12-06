package view;

import interfaceadapter.choosetimetable.ChooseTimetableController;
import interfaceadapter.coursedetails.ViewCourseDetailsController;
import interfaceadapter.generatetimetable.GenerateTimetablesController;
import interfaceadapter.generatetimetable.GenerateTimetablesController.Entry;
import interfaceadapter.generatetimetable.GenerateTimetablesPresenter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;

/** A temporary preview of the student's basket and generated timetables. */
final class TimetablePlannerPanel extends JPanel {
  private final GenerateTimetablesController generate;
  private final ChooseTimetableController choose;
  private final ViewCourseDetailsController details;
  private final Runnable onApplied;
  private final DefaultListModel<Entry> rows = new DefaultListModel<>();
  private final JList<Entry> basket = new JList<>(rows);
  private final JList<String> options = new JList<>();
  private final JTextArea summary = textArea(3);
  private final JTextArea preview = textArea(9);
  private final JButton apply = new JButton("Use this timetable");
  private final JButton stop = new JButton("Stop search");
  private SwingWorker<GenerateTimetablesPresenter, Void> worker;
  private GenerateTimetablesPresenter results;

  TimetablePlannerPanel(
      GenerateTimetablesController generate,
      ChooseTimetableController choose,
      ViewCourseDetailsController details,
      Runnable onApplied) {
    super(new BorderLayout(4, 4));
    this.generate = generate;
    this.choose = choose;
    this.details = details;
    this.onApplied = onApplied;
    setPreferredSize(new Dimension(740, 490));
    basket.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    options.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    basket.setVisibleRowCount(4);
    options.setVisibleRowCount(6);
    JPanel top = new JPanel(new BorderLayout());
    top.setBorder(BorderFactory.createTitledBorder("Course basket"));
    top.add(new JScrollPane(basket), BorderLayout.CENTER);
    JButton edit = new JButton("Edit components");
    JButton remove = new JButton("Remove course");
    JButton search = new JButton("Generate timetables");
    edit.addActionListener(
        event -> {
          Entry entry = basket.getSelectedValue();
          if (entry != null && editOffering(this, entry.id(), entry.label(), generate, details)) {
            reset();
          }
        });
    remove.addActionListener(
        event -> {
          Entry entry = basket.getSelectedValue();
          if (entry != null) {
            generate.remove(entry.id());
            reset();
          }
        });
    search.addActionListener(event -> start());
    stop.addActionListener(
        event -> {
          cancel();
          summary.setText("Search stopped. Your timetable is unchanged.");
        });
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING));
    for (JButton b : List.of(edit, remove, search, stop)) {
      buttons.add(b);
    }
    top.add(buttons, BorderLayout.SOUTH);
    add(top, BorderLayout.NORTH);
    JPanel middle = new JPanel(new BorderLayout(4, 4));
    middle.add(new JScrollPane(summary), BorderLayout.NORTH);
    options.getAccessibleContext().setAccessibleName("Generated timetables");
    preview.getAccessibleContext().setAccessibleName("Selected timetable details");
    var split =
        new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(options), new JScrollPane(preview));
    split.setResizeWeight(0.42);
    middle.add(split, BorderLayout.CENTER);
    add(middle, BorderLayout.CENTER);
    options.addListSelectionListener(
        event -> {
          int index = options.getSelectedIndex();
          preview.setText(results == null ? "" : results.details(index));
          preview.setCaretPosition(0);
          apply.setEnabled(results != null && index >= 0);
        });
    apply.addActionListener(
        event -> {
          var feedback = choose.apply(results, options.getSelectedIndex());
          summary.setText(feedback.message());
          apply.setEnabled(false);
          if (feedback.applied()) {
            onApplied.run();
          }
        });
    add(apply, BorderLayout.SOUTH);
    reset();
  }

  private static JTextArea textArea(int rows) {
    JTextArea text = new JTextArea(rows, 32);
    text.setEditable(false);
    text.setLineWrap(true);
    text.setWrapStyleWord(true);
    return text;
  }

  private void reset() {
    cancel();
    rows.clear();
    generate.entries().forEach(rows::addElement);
    clearOptions();
    summary.setText(
        "Choose the courses and component types to generate. Sections outside the basket stay"
            + " fixed. Basket sections on your timetable can move. Preview an option before"
            + " applying it.");
  }

  private void clearOptions() {
    results = null;
    options.setListData(new String[0]);
    preview.setText("");
    apply.setEnabled(false);
  }

  /** Stops background work when the window closes or its inputs change. */
  void cancel() {
    if (worker != null) {
      worker.cancel(true);
      worker = null;
    }
    stop.setEnabled(false);
  }

  private void start() {
    cancel();
    clearOptions();
    var task = generate.prepareSearch();
    summary.setText("Comparing timetables…");
    stop.setEnabled(true);
    worker =
        new SwingWorker<>() {
          @Override
          protected GenerateTimetablesPresenter doInBackground() {
            return task.get();
          }

          @Override
          protected void done() {
            if (worker != this) {
              return;
            }
            worker = null;
            stop.setEnabled(false);
            try {
              results = get();
              summary.setText(results.summary());
              summary.setCaretPosition(0);
              List<String> labels = new ArrayList<>();
              for (String label : results.labels()) {
                labels.add("Option " + (labels.size() + 1) + " · " + label);
              }
              options.setListData(labels.toArray(String[]::new));
              if (!labels.isEmpty()) {
                options.setSelectedIndex(0);
              }
            } catch (InterruptedException ex) {
              Thread.currentThread().interrupt();
              summary.setText("Search interrupted. Generate again.");
            } catch (ExecutionException ex) {
              summary.setText("Timetables could not be generated. Your timetable is unchanged.");
            }
          }
        };
    worker.execute();
  }

  static boolean editOffering(
      Component parent,
      String id,
      String label,
      GenerateTimetablesController basket,
      ViewCourseDetailsController details) {
    var page = details.open(id);
    if (page.id().isEmpty() || page.cancelled() || page.methods().isEmpty()) {
      JOptionPane.showMessageDialog(
          parent,
          page.id().isEmpty()
              ? page.text()
              : "This offering is cancelled or has no published sections.");
      return false;
    }
    List<String> previous =
        basket.entries().stream()
            .filter(e -> e.id().equals(id))
            .map(Entry::methods)
            .findFirst()
            .orElse(page.verified() ? page.required() : page.methods());
    JPanel form = new JPanel(new GridLayout(0, 1));
    form.add(
        new JLabel(
            page.verified()
                ? "Required components are selected. Add optional components below."
                : "Component rules are unverified. Check the course notes and choose the types you"
                    + " need."));
    List<JCheckBox> boxes = new ArrayList<>();
    for (String method : page.methods()) {
      boolean required = page.verified() && page.required().contains(method);
      String name =
          switch (method) {
            case "LEC" -> "Lecture";
            case "TUT" -> "Tutorial";
            case "PRA" -> "Practical";
            default -> method;
          };
      JCheckBox box =
          new JCheckBox(
              name + (required ? " (required)" : ""), required || previous.contains(method));
      box.setActionCommand(method);
      box.setEnabled(!required);
      boxes.add(box);
      form.add(box);
    }
    JButton notes = new JButton("Read course notes and section details");
    notes.addActionListener(event -> showDetails(parent, page.title(), page.text()));
    form.add(notes);
    while (JOptionPane.showConfirmDialog(
            parent, form, label, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
        == JOptionPane.OK_OPTION) {
      List<String> methods =
          boxes.stream().filter(JCheckBox::isSelected).map(JCheckBox::getActionCommand).toList();
      if (!methods.isEmpty()) {
        basket.put(new Entry(id, label, methods));
        return true;
      }
      JOptionPane.showMessageDialog(parent, "Choose at least one component type.");
    }
    return false;
  }

  static void showDetails(Component parent, String title, String details) {
    JTextArea text = textArea(24);
    text.setColumns(68);
    text.setText(details);
    text.setCaretPosition(0);
    JOptionPane.showMessageDialog(parent, new JScrollPane(text), title, JOptionPane.PLAIN_MESSAGE);
  }
}
