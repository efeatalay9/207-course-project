package dataaccess.plan;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import domain.SavedPlan;
import domain.SavedSection;
import domain.SelectedSection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import usecase.plan.PlanAccessException;
import usecase.plan.PlanDataAccess;

/**
 * Stores plans as small, human-readable JSON files.
 *
 * <pre>
 * {
 *   "format": "uoft-timetable-plan",
 *   "version": 2,
 *   "savedAt": "2026-11-24T23:00:00Z",
 *   "selections": [ {
 *     "offeringId": "...",
 *     "sectionName": "LEC0101",
 *     "savedDetails": { "courseCode": "CSC207H1", "courseTitle": "...", "term": "F" },
 *     "catalogueScope": { "session": "20269", "division": "ARTSC" }
 *   } ]
 * }
 * </pre>
 *
 * <p>{@code savedDetails} is a copy made when saving, so a section that later leaves the
 * catalogue can still be named. It is never treated as live data. {@code catalogueScope} records
 * which live search found the offering, so it can be fetched again after a restart. Both are left
 * out when unknown, and version 1 files without them still open.
 *
 * <p>Saving writes a temporary file first and then replaces the target, so a failed write never
 * leaves a half-written plan behind.
 */
public final class JsonPlanFileDataAccess implements PlanDataAccess {
  static final String FORMAT = "uoft-timetable-plan";

  private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

  @Override
  public void save(String location, SavedPlan plan) throws PlanAccessException {
    final Path target = toPath(location);
    JsonObject root = new JsonObject();
    root.addProperty("format", FORMAT);
    root.addProperty("version", plan.version());
    root.addProperty("savedAt", plan.savedAt().toString());
    JsonArray selections = new JsonArray();
    for (SavedSection section : plan.sections()) {
      selections.add(toJson(section));
    }
    root.add("selections", selections);

    Path directory = target.toAbsolutePath().getParent();
    Path temporary = null;
    try {
      temporary = Files.createTempFile(directory, ".plan-", ".tmp");
      Files.writeString(temporary, gson.toJson(root) + System.lineSeparator(),
          StandardCharsets.UTF_8);
      move(temporary, target);
    } catch (IOException exception) {
      deleteQuietly(temporary);
      throw new PlanAccessException("Could not write the plan file.", exception);
    }
  }

  @Override
  public SavedPlan load(String location) throws PlanAccessException {
    Path source = toPath(location);
    String text;
    try {
      text = Files.readString(source, StandardCharsets.UTF_8);
    } catch (NoSuchFileException exception) {
      throw new PlanAccessException("The plan file does not exist.", exception);
    } catch (IOException exception) {
      throw new PlanAccessException("Could not read the plan file.", exception);
    }

    try {
      JsonObject root = JsonParser.parseString(text).getAsJsonObject();
      if (!FORMAT.equals(string(root, "format"))) {
        throw invalid();
      }
      int version = integer(root, "version");
      Instant savedAt = Instant.parse(string(root, "savedAt"));
      List<SavedSection> sections = new ArrayList<>();
      for (JsonElement element : array(root, "selections")) {
        sections.add(fromJson(element.getAsJsonObject()));
      }
      return new SavedPlan(version, savedAt, sections);
    } catch (JsonParseException | IllegalStateException | DateTimeParseException
        | IllegalArgumentException exception) {
      throw new PlanAccessException("The file is not a valid timetable plan.", exception);
    }
  }

  private static JsonObject toJson(SavedSection section) {
    JsonObject item = new JsonObject();
    item.addProperty("offeringId", section.selection().offeringId());
    item.addProperty("sectionName", section.selection().sectionName());
    JsonObject details = new JsonObject();
    addIfKnown(details, "courseCode", section.courseCode());
    addIfKnown(details, "courseTitle", section.courseTitle());
    addIfKnown(details, "term", section.term());
    if (details.size() > 0) {
      item.add("savedDetails", details);
    }
    if (section.hasCatalogueScope()) {
      JsonObject scope = new JsonObject();
      scope.addProperty("session", section.catalogueSession());
      scope.addProperty("division", section.catalogueDivision());
      item.add("catalogueScope", scope);
    }
    return item;
  }

  private static SavedSection fromJson(JsonObject item) {
    SelectedSection selection =
        new SelectedSection(string(item, "offeringId"), string(item, "sectionName"));
    JsonObject details = optionalObject(item, "savedDetails");
    JsonObject scope = optionalObject(item, "catalogueScope");
    if (scope.size() > 0) {
      // A scope is only useful with both parts, so a half-written one is a broken file.
      string(scope, "session");
      string(scope, "division");
    }
    return new SavedSection(selection,
        optionalString(details, "courseCode"),
        optionalString(details, "courseTitle"),
        optionalString(details, "term"),
        optionalString(scope, "session"),
        optionalString(scope, "division"));
  }

  private static void addIfKnown(JsonObject object, String name, String value) {
    if (!value.isEmpty()) {
      object.addProperty(name, value);
    }
  }

  // Optional objects may be absent; when present they must really be objects.
  private static JsonObject optionalObject(JsonObject object, String name) {
    JsonElement element = object.get(name);
    if (element == null) {
      return new JsonObject();
    }
    if (!element.isJsonObject()) {
      throw new IllegalArgumentException("Not an object: " + name);
    }
    return element.getAsJsonObject();
  }

  // Optional text may be absent; when present it must be a string.
  private static String optionalString(JsonObject object, String name) {
    JsonElement element = object.get(name);
    if (element == null) {
      return "";
    }
    if (!element.isJsonPrimitive() || !((JsonPrimitive) element).isString()) {
      throw new IllegalArgumentException("Not text: " + name);
    }
    return element.getAsString();
  }

  // Required text fields must be present, be strings, and not be blank.
  private static String string(JsonObject object, String name) {
    JsonElement element = object.get(name);
    if (element == null || !element.isJsonPrimitive()
        || !((JsonPrimitive) element).isString() || element.getAsString().isBlank()) {
      throw new IllegalArgumentException("Missing field: " + name);
    }
    return element.getAsString();
  }

  // The version must be a whole number; 1.5 or "1" is rejected instead of rounded.
  private static int integer(JsonObject object, String name) {
    JsonElement element = object.get(name);
    if (element == null || !element.isJsonPrimitive() || !((JsonPrimitive) element).isNumber()) {
      throw new IllegalArgumentException("Missing field: " + name);
    }
    try {
      return element.getAsBigDecimal().intValueExact();
    } catch (ArithmeticException exception) {
      throw new IllegalArgumentException("Not a whole number: " + name, exception);
    }
  }

  private static JsonArray array(JsonObject object, String name) {
    JsonElement element = object.get(name);
    if (element == null || !element.isJsonArray()) {
      throw new IllegalArgumentException("Missing field: " + name);
    }
    return element.getAsJsonArray();
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("Unknown plan format.");
  }

  private static Path toPath(String location) throws PlanAccessException {
    try {
      return Path.of(location);
    } catch (InvalidPathException exception) {
      throw new PlanAccessException("The plan location is not a valid file path.", exception);
    }
  }

  private static void move(Path temporary, Path target) throws IOException {
    try {
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException exception) {
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static void deleteQuietly(Path file) {
    if (file == null) {
      return;
    }
    try {
      Files.deleteIfExists(file);
    } catch (IOException ignored) {
      // The original error is more useful to the student than a cleanup failure.
    }
  }
}
