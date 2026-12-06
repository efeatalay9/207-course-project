package dataaccess.fit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import domain.ComponentRequirements;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Matches reviewed rules against exact source evidence. Changed notes, links, or section sets
 * invalidate the rule, including when the offering ID stays the same.
 */
public final class VerifiedComponentRules {
  private static final JsonArray RULES = readRules();

  private VerifiedComponentRules() {}

  /** Returns a verified rule only when both identity and scheduling evidence still match. */
  public static ComponentRequirements resolve(JsonObject offering) {
    JsonObject evidence = evidence(offering);
    for (JsonElement element : RULES) {
      JsonObject rule = element.getAsJsonObject();
      if (rule.get("offeringId").equals(offering.get("id"))
          && evidence(rule.getAsJsonObject("evidence")).equals(evidence)) {
        return new ComponentRequirements(
            true,
            strings(rule.getAsJsonArray("required")),
            strings(rule.getAsJsonArray("optional")),
            rule.get("source").getAsString());
      }
    }
    return ComponentRequirements.unknown();
  }

  // Meeting times are checked afresh by the scheduler. Requirements depend on these source facts.
  private static JsonObject evidence(JsonObject offering) {
    JsonObject result = new JsonObject();
    for (String field : List.of("code", "sessions", "primaryTeachMethod", "notes")) {
      result.add(field, offering.get(field));
    }
    JsonArray sections = new JsonArray();
    JsonArray sourceSections = offering.getAsJsonArray("sections");
    if (sourceSections != null) {
      for (JsonElement element : sourceSections) {
        JsonObject section = element.getAsJsonObject();
        JsonObject identity = new JsonObject();
        for (String field :
            List.of(
                "name",
                "teachMethod",
                "sectionNumber",
                "subTitle",
                "notes",
                "linkedMeetingSections")) {
          identity.add(field, section.get(field));
        }
        sections.add(identity);
      }
    }
    sections.asList().sort(java.util.Comparator.comparing(
        section -> section.getAsJsonObject().get("name").getAsString()));
    result.add("sections", sections);
    return result;
  }

  private static List<String> strings(JsonArray values) {
    return values.asList().stream().map(JsonElement::getAsString).toList();
  }

  private static JsonArray readRules() {
    try (InputStream input =
        VerifiedComponentRules.class.getResourceAsStream("/fit/component-rules.json")) {
      if (input == null) {
        throw new IllegalStateException("Missing reviewed component rules resource.");
      }
      return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
          .getAsJsonArray();
    } catch (java.io.IOException exception) {
      throw new IllegalStateException("Could not read reviewed component rules.", exception);
    }
  }
}
