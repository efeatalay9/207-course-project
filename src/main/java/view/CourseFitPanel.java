package view;

import interfaceadapter.addcombination.AddCombinationController;
import interfaceadapter.findfit.FindFittingCoursesController;
import interfaceadapter.findfit.FindFittingCoursesController.PreparedCheck;
import interfaceadapter.findfit.FindFittingCoursesViewModel;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Card;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Combination;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Suggestion;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.SwingWorker;

/** Independent Swing fit display; scheduling and outcome wording belong to other layers. */
public final class CourseFitPanel extends JPanel {
  private final JCheckBox enabled = new JCheckBox("Fits My Timetable");
  private final JButton retry = new JButton("Check again");
  private final JPanel cards = new JPanel();
  private final JScrollPane scroll = new JScrollPane(cards);
  private final JLabel message = new JLabel("Search for a course to check fit.");
  private final FindFittingCoursesController controller;
  private final FindFittingCoursesViewModel model;
  private final BiConsumer<String, String> showSection;
  private final AddCombinationController addCombination;
  private final Runnable afterAdd;
  private List<String> offeringIds = List.of();
  private SwingWorker<Void, Void> worker;
  private long revision;

  /** Connects the fit flow and an identity-based action locating a section in the original list. */
  public CourseFitPanel(
      FindFittingCoursesController controller,
      FindFittingCoursesViewModel model,
      BiConsumer<String, String> showSection) {
    this(controller, model, showSection, null, () -> {});
  }

  /** Connects optional complete-choice addition and a callback refreshing dependent views. */
  public CourseFitPanel(
      FindFittingCoursesController controller,
      FindFittingCoursesViewModel model,
      BiConsumer<String, String> showSection,
      AddCombinationController addCombination,
      Runnable afterAdd) {
    super(new BorderLayout(4, 2));
    this.addCombination = addCombination;
    this.afterAdd = afterAdd;
    this.controller = controller;
    this.model = model;
    this.showSection = showSection;
    setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
    JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    controls.add(enabled);
    controls.add(retry);
    controls.add(message);
    add(controls, BorderLayout.NORTH);
    cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
    scroll.setPreferredSize(new Dimension(650, 76));
    scroll.setVisible(false);
    add(scroll, BorderLayout.CENTER);
    message.putClientProperty("html.disable", Boolean.TRUE);

    enabled.addActionListener(event -> refresh(offeringIds));
    retry.addActionListener(event -> refresh(offeringIds));
    retry.setEnabled(false);
  }

  /**
   * Rechecks current offerings after search, add/remove, or a later plan-replacement notification.
   */
  public void refresh(List<String> ids) {
    model.setActionMessage("");
    offeringIds = List.copyOf(ids);
    final long current = ++revision;
    controller.invalidate();
    if (worker != null) {
      worker.cancel(true);
    }
    cards.removeAll();
    retry.setEnabled(enabled.isSelected() && !ids.isEmpty());
    scroll.setVisible(enabled.isSelected() && !ids.isEmpty());
    if (!enabled.isSelected() || ids.isEmpty()) {
      message.setText(
          enabled.isSelected()
              ? "Search for a course to check fit."
              : "All sections are shown. Choose a section to add it.");
      redraw();
      return;
    }
    message.setText("Checking combinations…");
    redraw();
    PreparedCheck task = controller.prepare(ids);
    worker =
        new SwingWorker<>() {
          @Override
          protected Void doInBackground() {
            task.compute();
            return null;
          }

          @Override
          protected void done() {
            if (current != revision) {
              return;
            }
            try {
              get();
              if (task.publish()) {
                render();
              } else {
                message.setText("Timetable changed. Check again for current results.");
              }
            } catch (CancellationException exception) {
              message.setText("Check cancelled. Check again when ready.");
            } catch (InterruptedException exception) {
              Thread.currentThread().interrupt();
              message.setText("Check interrupted. Try again.");
            } catch (ExecutionException exception) {
              message.setText("Could not check fit. Try again.");
            }
          }
        };
    worker.execute();
  }

  private void render() {
    cards.removeAll();
    message.setText(
        model.actionMessage().isEmpty()
            ? "All sections remain available. Hover for check scope."
            : model.actionMessage());
    message.setToolTipText(model.state().message());
    for (Card card : model.state().cards()) {
      JPanel row = new JPanel(new BorderLayout(4, 2));
      row.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
      JLabel title = new JLabel(card.title() + " — " + card.status());
      title.putClientProperty("html.disable", Boolean.TRUE);
      title.setForeground(
          switch (card.tone()) {
            case FIT -> new Color(20, 100, 50);
            case CONFLICT -> new Color(160, 35, 35);
            case UNCERTAIN -> new Color(130, 85, 0);
            case UNAVAILABLE -> Color.DARK_GRAY;
          });
      row.add(title, BorderLayout.NORTH);
      JTextArea explanation = new JTextArea(card.explanation());
      explanation.setEditable(false);
      explanation.setLineWrap(true);
      explanation.setWrapStyleWord(true);
      explanation.setBackground(row.getBackground());
      explanation.setRows(3);
      JScrollPane details = new JScrollPane(explanation);
      details.setPreferredSize(new Dimension(600, 64));
      details.setVisible(false);
      JPanel suggestions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
      JToggleButton expand = new JToggleButton("Details");
      expand.setToolTipText("Show the explanation and full meeting times");
      suggestions.add(expand);
      if (!card.combinations().isEmpty()) {
        JComboBox<Combination> choices =
            new JComboBox<>(card.combinations().toArray(Combination[]::new));
        choices.setToolTipText("Choose another verified lecture/tutorial/practical combination");
        choices
            .getAccessibleContext()
            .setAccessibleName("Fitting combinations for " + card.title());
        suggestions.add(choices);
        JButton add = new JButton("Add this combination");
        add.setEnabled(addCombination != null);
        add.addActionListener(event -> {
          Combination choice = choices.getItemAt(choices.getSelectedIndex());
          addCombination.add(choice.sections());
          String outcome = model.actionMessage();
          afterAdd.run();
          model.setActionMessage(outcome);
          message.setText(outcome);
        });
        suggestions.add(add);
        JPanel showButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        suggestions.add(showButtons);
        Runnable displayChoice =
            () -> {
              Combination choice = choices.getItemAt(choices.getSelectedIndex());
              explanation.setText(card.explanation());
              showButtons.removeAll();
              for (Suggestion suggestion : choice.sections()) {
                JButton show = new JButton("Show " + suggestion.sectionName());
                show.setToolTipText(suggestion.description());
                show.putClientProperty("html.disable", Boolean.TRUE);
                show.addActionListener(
                    event -> showSection.accept(suggestion.offeringId(), suggestion.sectionName()));
                showButtons.add(show);
                explanation.append("\n" + suggestion.description());
              }
              explanation.setCaretPosition(0);
              showButtons.revalidate();
              showButtons.repaint();
            };
        choices.addActionListener(event -> displayChoice.run());
        displayChoice.run();
      }
      row.add(suggestions, BorderLayout.CENTER);
      row.add(details, BorderLayout.SOUTH);
      row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
      expand.addActionListener(event -> {
        details.setVisible(expand.isSelected());
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        redraw();
      });
      cards.add(row);
    }
    redraw();
  }

  private void redraw() {
    cards.revalidate();
    cards.repaint();
    revalidate();
  }
}
