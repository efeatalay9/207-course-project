package dataaccess.prerequisites;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import usecase.checkprerequisites.CheckPrerequisitesRequest;
import usecase.checkprerequisites.PrerequisiteEvaluation;
import usecase.checkprerequisites.PrerequisiteEvaluator;
import usecase.checkprerequisites.PrerequisiteRule;
import usecase.checkprerequisites.PrerequisiteRuleLookup;
import usecase.checkprerequisites.RuleEvaluator;

/** Checks a selected offering against the bundled prerequisite rules. */
public final class ArchivedPrerequisiteEvaluator implements PrerequisiteEvaluator {
  private final PrerequisiteRuleLookup catalog;

  private ArchivedPrerequisiteEvaluator(PrerequisiteRuleLookup catalog) {
    this.catalog = catalog;
  }

  /** Loads the archived rules from the app's resources. */
  public static ArchivedPrerequisiteEvaluator loadBundled() throws IOException {
    try (InputStream input =
        ArchivedPrerequisiteEvaluator.class.getResourceAsStream(
            "/prerequisites/prerequisites.json")) {
      if (input == null) {
        throw new IOException("Bundled prerequisite rules are missing.");
      }

      return new ArchivedPrerequisiteEvaluator(PrerequisiteCatalog.fromJson(input.readAllBytes()));
    }
  }

  @Override
  public PrerequisiteEvaluation evaluate(CheckPrerequisitesRequest request) {
    Map<String, BigDecimal> grades = new HashMap<>();
    for (String courseCode : request.grades.keySet()) {
      grades.put(courseCode, BigDecimal.valueOf(request.grades.get(courseCode)));
    }

    RuleEvaluator.Profile profile =
        new RuleEvaluator.Profile(
            request.completedCourses,
            grades,
            request.completeHistory,
            null,
            Map.of(),
            Map.of(),
            null);

    PrerequisiteRuleLookup.Match match;
    if (request.bundledSnapshot) {
      match = catalog.findBundled(request.offeringId, request.courseCode);
    } else if (request.prerequisiteText.isEmpty()) {
      String explanation =
          "The selected catalogue did not provide prerequisite wording for this offering.";
      match =
          new PrerequisiteRuleLookup.Match(
              new PrerequisiteRule.NeedsReview(explanation),
              "",
              removeTimetableInstructions(request.prerequisiteNotes));
    } else {
      match =
          catalog.findCurrent(
              request.offeringId,
              request.courseCode,
              normalizePlainText(request.prerequisiteText.get()),
              removeTimetableInstructions(request.prerequisiteNotes));
    }

    return RuleEvaluator.evaluateMatch(match, profile);
  }

  private static String normalizePlainText(String text) {
    String cleanedText = text.replaceAll("(?i)</?p\\s*>", "\n").replace("\u200B", "");
    StringBuilder result = new StringBuilder();

    for (String line : cleanedText.split("\\R")) {
      String cleanedLine = line.replaceAll("(?U)\\s+", " ").trim();
      if (!cleanedLine.isEmpty()) {
        if (result.length() > 0) {
          result.append('\n');
        }
        result.append(cleanedLine);
      }
    }

    return result.toString();
  }

  private static List<String> removeTimetableInstructions(List<String> notes) {
    List<String> filteredNotes = new ArrayList<>();

    for (String note : notes) {
      if (!note.trim().startsWith("<p><strong>Timetable Instructions</strong></p>")) {
        filteredNotes.add(note);
      }
    }

    return filteredNotes;
  }
}
