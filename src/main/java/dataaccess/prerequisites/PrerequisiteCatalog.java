package dataaccess.prerequisites;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import usecase.checkprerequisites.PrerequisiteRule;
import usecase.checkprerequisites.PrerequisiteRuleLookup;
import usecase.checkprerequisites.ScopedCreditRequirement.EarnedCourse;

/** Downloads catalogue rules and evaluates a bounded set of operations on local student data. */
public final class PrerequisiteCatalog implements PrerequisiteRuleLookup {
  private static final int MAX_BYTES = 5_000_000;
  private static final String COURSE_CODE = "[A-Z]{3,4}[0-9]{2,3}[HY][0-9]";
  private final Map<String, Entry> offerings;

  /** Identifies the outcome of checking a published rule against the student profile. */
  public enum Status {
    MET,
    NOT_MET,
    NEEDS_REVIEW,
    NONE_LISTED
  }

  /** Supply earned course codes and credits as of the applicable prerequisite deadline. */
  public record Profile(
      Set<String> completed,
      Map<String, BigDecimal> grades,
      boolean historyComplete,
      BigDecimal earnedCredits,
      Map<String, Boolean> confirmedFacts,
      Map<String, EarnedCourse> earnedCourses,
      BigDecimal cumulativeGpa) {
    /** Copies the supplied history and validates a cumulative GPA when provided. */
    public Profile {
      completed = Set.copyOf(completed);
      grades = Map.copyOf(grades);
      confirmedFacts = Map.copyOf(confirmedFacts);
      earnedCourses = Map.copyOf(earnedCourses);
      if (cumulativeGpa != null) {
        validateGpa(cumulativeGpa);
      }
    }

    /** Builds a profile with aggregate credits and confirmed facts. */
    public Profile(
        Set<String> completed,
        Map<String, BigDecimal> grades,
        boolean historyComplete,
        BigDecimal earnedCredits,
        Map<String, Boolean> confirmedFacts) {
      this(completed, grades, historyComplete, earnedCredits, confirmedFacts, Map.of(), null);
    }
  }

  /** Carries the decision, original catalogue wording and explanation. */
  public record Result(Status status, String publishedText, List<String> notes, String message) {}

  private record Entry(String code, String text, List<String> notes, PrerequisiteRule rule) {}

  private PrerequisiteCatalog(Map<String, Entry> offerings) {
    this.offerings = Map.copyOf(offerings);
  }

  /** Downloads the rule catalogue without sending any student information. */
  public static PrerequisiteCatalog fetch(URI url) throws IOException, InterruptedException {
    HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    HttpRequest request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(10)).GET().build();
    HttpResponse<InputStream> response =
        client.send(request, HttpResponse.BodyHandlers.ofInputStream());
    try (InputStream body = response.body()) {
      if (response.statusCode() != 200) {
        throw new IOException("Rules request returned HTTP " + response.statusCode());
      }
      return fromJson(body.readNBytes(MAX_BYTES + 1));
    }
  }

  /** Validates a versioned rule document and indexes its offerings. */
  public static PrerequisiteCatalog fromJson(byte[] bytes) throws IOException {
    if (bytes.length > MAX_BYTES) {
      throw new IOException("Prerequisite file is too large");
    }
    try {
      JsonObject document =
          JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
      BigDecimal version = number(document, "version");
      boolean versionTwo = version.compareTo(BigDecimal.valueOf(2)) == 0;
      require(version.compareTo(BigDecimal.ONE) == 0 || versionTwo, "Unsupported format version");
      string(document, "capturedAt");
      Map<String, Entry> entries = new HashMap<>();
      for (JsonElement element : document.getAsJsonArray("offerings")) {
        JsonObject value = element.getAsJsonObject();
        String id = string(value, "id");
        require(!id.isBlank() && !entries.containsKey(id), "Repeated or blank offering ID");
        JsonObject rule = value.getAsJsonObject("rule");
        validateRule(rule, 0, versionTwo);
        List<String> notes = new ArrayList<>();
        if (value.has("notes")) {
          for (JsonElement note : value.getAsJsonArray("notes")) {
            notes.add(string(note, "notes"));
          }
        }
        String code = string(value, "code");
        require(!code.isBlank(), "Blank course code");
        entries.put(
            id,
            new Entry(code, string(value, "publishedText"), List.copyOf(notes), parseRule(rule)));
      }
      require(!entries.isEmpty(), "Empty offering list");
      return new PrerequisiteCatalog(entries);
    } catch (JsonParseException
        | IllegalArgumentException
        | IllegalStateException
        | NullPointerException
        | ClassCastException malformed) {
      throw new IOException("Invalid prerequisite file: " + malformed.getMessage(), malformed);
    }
  }

  /** Returns the number of offerings with prerequisite entries. */
  public int size() {
    return offerings.size();
  }

  @Override
  public Match findBundled(String offeringId, String courseCode) {
    Entry entry = offerings.get(offeringId);
    if (entry == null || !entry.code().equals(courseCode)) {
      return new Match(
          new PrerequisiteRule.NeedsReview("No matching offering in the prerequisite file"),
          "",
          List.of());
    }
    return new Match(entry.rule(), entry.text(), entry.notes());
  }

  @Override
  public Match findCurrent(String offeringId, String courseCode, String text, List<String> notes) {
    Entry entry = offerings.get(offeringId);
    if (entry == null
        || !entry.code().equals(courseCode)
        || !entry.text().equals(text)
        || !entry.notes().equals(notes)) {
      return new Match(
          new PrerequisiteRule.NeedsReview(
              "The current offering or prerequisite wording differs from the rule file"),
          text == null ? "" : text,
          notes);
    }
    return new Match(entry.rule(), entry.text(), entry.notes());
  }

  private static PrerequisiteRule parseRule(JsonObject rule) {
    return switch (string(rule, "op")) {
      case "none" -> new PrerequisiteRule.NoneListed();
      case "review" -> new PrerequisiteRule.NeedsReview(string(rule, "reason"));
      case "course" ->
          new PrerequisiteRule.Course(
              string(rule, "code"), rule.has("minGrade") ? number(rule, "minGrade") : null);
      case "credits" -> new PrerequisiteRule.Credits(number(rule, "minimum"));
      case "cgpa" -> new PrerequisiteRule.Gpa(number(rule, "minimum"));
      case "scopedCredits" ->
          new PrerequisiteRule.ScopedCredits(
              rule.has("codes") ? creditCodes(rule) : Set.of(),
              rule.has("subject") ? string(rule, "subject") : null,
              rule.has("level") ? number(rule, "level").intValueExact() : null,
              rule.has("minimumLevel") ? number(rule, "minimumLevel").intValueExact() : null,
              number(rule, "minimum"));
      case "fact" -> new PrerequisiteRule.Fact(string(rule, "key"));
      case "all" -> new PrerequisiteRule.All(parseChildren(rule));
      case "any" -> new PrerequisiteRule.Any(parseChildren(rule));
      case "if" ->
          new PrerequisiteRule.Conditional(
              parseRule(rule.getAsJsonObject("condition")),
              parseRule(rule.getAsJsonObject("then")),
              parseRule(rule.getAsJsonObject("else")));
      default -> throw new IllegalStateException("Rule was never validated");
    };
  }

  private static List<PrerequisiteRule> parseChildren(JsonObject rule) {
    List<PrerequisiteRule> children = new ArrayList<>();
    for (JsonElement child : rule.getAsJsonArray("rules")) {
      children.add(parseRule(child.getAsJsonObject()));
    }
    return children;
  }

  private static void validateRule(JsonObject rule, int depth, boolean versionTwo) {
    require(depth <= 32, "Rule exceeds the nesting limit");
    String op = string(rule, "op");
    switch (op) {
      case "none" -> require(depth == 0, "None-listed is an offering status");
      case "review" -> string(rule, "reason");
      case "course" -> {
        require(string(rule, "code").matches(COURSE_CODE), "Invalid course code");
        if (rule.has("minGrade")) {
          validateThreshold(number(rule, "minGrade"));
        }
      }
      case "credits" -> validateThreshold(number(rule, "minimum"));
      case "cgpa" -> {
        require(versionTwo, "Cumulative GPA rules require format version 2");
        validateGpa(number(rule, "minimum"));
      }
      case "scopedCredits" -> {
        require(versionTwo, "Scoped credit rules require format version 2");
        validateScopedCredits(rule);
      }
      case "fact" -> {
        require(!string(rule, "key").isBlank(), "Blank fact key");
        string(rule, "label");
      }
      case "all", "any" -> {
        require(
            rule.getAsJsonArray("rules").size() >= 2,
            "A rule group needs two or more alternatives or requirements");
        for (JsonElement child : rule.getAsJsonArray("rules")) {
          validateRule(child.getAsJsonObject(), depth + 1, versionTwo);
        }
      }
      case "if" -> {
        validateRule(rule.getAsJsonObject("condition"), depth + 1, versionTwo);
        validateRule(rule.getAsJsonObject("then"), depth + 1, versionTwo);
        validateRule(rule.getAsJsonObject("else"), depth + 1, versionTwo);
      }
      default -> throw new IllegalArgumentException("Unknown rule operation: " + op);
    }
  }

  private static void validateThreshold(BigDecimal value) {
    require(
        value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(100)) <= 0,
        "Threshold outside 0–100");
  }

  private static void validateGpa(BigDecimal value) {
    require(
        value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(4)) <= 0,
        "Cumulative GPA outside 0–4");
  }

  private static void validateScopedCredits(JsonObject rule) {
    BigDecimal minimum = number(rule, "minimum");
    validateThreshold(minimum);
    require(minimum.signum() > 0, "Scoped credit minimum must be positive");
    if (rule.has("codes")) {
      require(
          !rule.has("subject") && !rule.has("level") && !rule.has("minimumLevel"),
          "A course list cannot also specify a subject or level");
      require(!creditCodes(rule).isEmpty(), "Expected a nonempty list of eligible course codes");
    } else {
      require(string(rule, "subject").matches("[A-Z]{3,4}"), "Invalid subject code");
      require(!(rule.has("level") && rule.has("minimumLevel")), "Specify exact or minimum level");
      if (rule.has("level")) {
        validateLevel(number(rule, "level"));
      }
      if (rule.has("minimumLevel")) {
        validateLevel(number(rule, "minimumLevel"));
      }
    }
  }

  private static Set<String> creditCodes(JsonObject rule) {
    Set<String> codes = new HashSet<>();
    for (JsonElement value : rule.getAsJsonArray("codes")) {
      String code = string(value, "codes");
      require(
          code.matches(COURSE_CODE) && codes.add(code),
          "Invalid or duplicate eligible course code");
    }
    return codes;
  }

  private static void validateLevel(BigDecimal value) {
    require(
        value.compareTo(BigDecimal.valueOf(100)) >= 0
            && value.compareTo(BigDecimal.valueOf(900)) <= 0
            && value.stripTrailingZeros().scale() <= 0
            && validLevel(value.intValue()),
        "Invalid course level");
  }

  private static boolean validLevel(int level) {
    return level >= 100 && level <= 900 && level % 100 == 0;
  }

  private static String string(JsonObject object, String key) {
    return string(object.get(key), key);
  }

  private static String string(JsonElement value, String key) {
    require(
        value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString(),
        "Expected text for " + key);
    return value.getAsString();
  }

  private static BigDecimal number(JsonObject object, String key) {
    JsonElement value = object.get(key);
    require(
        value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber(),
        "Expected number for " + key);
    return value.getAsBigDecimal();
  }

  private static void require(boolean condition, String error) {
    if (!condition) {
      throw new IllegalArgumentException(error);
    }
  }
}
