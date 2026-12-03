package dataaccess.prerequisites;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import usecase.checkprerequisites.CheckPrerequisitesRequest;
import usecase.checkprerequisites.PrerequisiteEvaluation;
import usecase.checkprerequisites.PrerequisiteEvaluator;

/** Checks a selected offering against the bundled prerequisite rules. */
public final class ArchivedPrerequisiteEvaluator implements PrerequisiteEvaluator {
  private final PrerequisiteCatalog catalog;

  private ArchivedPrerequisiteEvaluator(PrerequisiteCatalog catalog) {
    this.catalog = catalog;
  }

  /** Loads the archived rules from the app's resources. */
  public static ArchivedPrerequisiteEvaluator loadBundled() throws IOException {
    try (InputStream input = ArchivedPrerequisiteEvaluator.class
        .getResourceAsStream("/prerequisites/prerequisites.json")) {
      if (input == null) {
        throw new IOException("Bundled prerequisite rules are missing.");
      }

      return new ArchivedPrerequisiteEvaluator(
          PrerequisiteCatalog.fromJson(input.readAllBytes()));
    }
  }

  @Override
  public PrerequisiteEvaluation evaluate(CheckPrerequisitesRequest request) {
    Map<String, BigDecimal> grades = new HashMap<>();
    for (String courseCode : request.grades.keySet()) {
      grades.put(courseCode, BigDecimal.valueOf(request.grades.get(courseCode)));
    }

    PrerequisiteCatalog.Profile profile = new PrerequisiteCatalog.Profile(
        request.completedCourses, grades, request.completeHistory, null, Map.of());

    PrerequisiteCatalog.Result result;
    if (request.bundledSnapshot) {
      result = catalog.check(request.offeringId, request.courseCode, profile);
    } else if (request.prerequisiteText.isEmpty()) {
      return new PrerequisiteEvaluation(
          PrerequisiteEvaluation.NEEDS_REVIEW,
          "",
          "The selected catalogue did not provide prerequisite wording for this offering.");
    } else {
      result = catalog.checkCurrent(
          request.offeringId,
          request.courseCode,
          normalizePlainText(request.prerequisiteText.get()),
          removeTimetableInstructions(request.prerequisiteNotes),
          profile);
    }

    String status = result.status().name();
    if ("NONE_LISTED".equals(status)) {
      status = PrerequisiteEvaluation.NO_PREREQUISITE_LISTED;
    }

    String publishedEvidence = result.publishedText();
    if (!result.notes().isEmpty()) {
      publishedEvidence += "\n\nCatalogue notes:\n" + String.join("\n", result.notes());
    }

    return new PrerequisiteEvaluation(status, publishedEvidence, result.message());
  }

  private static String normalizePlainText(String text) {
    String cleanedText = text
        .replaceAll("(?i)</?p\\s*>", "\n")
        .replace("\u200B", "");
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