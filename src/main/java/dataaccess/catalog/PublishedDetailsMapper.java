package dataaccess.catalog;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import domain.CourseDetails;
import domain.CourseDetails.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Extracts optional display fields from both the live response and snapshots of that response. */
final class PublishedDetailsMapper {
  private static final Pattern BREAKS = Pattern.compile("(?i)<(?:br\\s*/?|/p|/li|/div|/tr)\\s*>");
  private static final Pattern TAGS = Pattern.compile("<[^>]+>");
  private static final Pattern ENTITIES = Pattern.compile("&#(x[0-9a-fA-F]+|[0-9]+);");
  private static final Map<String, String> GROUPS =
      Map.ofEntries(
          Map.entry("post", "Program"),
          Map.entry("subject", "Subject"),
          Map.entry("subjectPost", "Subject program"),
          Map.entry("typeOfProgram", "Program type"),
          Map.entry("primaryOrg", "Primary division"),
          Map.entry("associatedOrg", "Associated division"),
          Map.entry("secondOrg", "Second division"),
          Map.entry("adminOrg", "Administrative division"),
          Map.entry("designation", "Designation"),
          Map.entry("collaborativeOrgGroupCode", "Collaborative group"),
          Map.entry("yearOfStudy", "Year of study"));

  private PublishedDetailsMapper() {}

  static CourseDetails read(JsonObject source) {
    List<Field> course = new ArrayList<>();
    JsonObject info = object(source.get("cmCourseInfo"));
    add(course, "Faculty or division", name(source.get("faculty")));
    add(course, "Calendar division", value(info, "division"));
    add(course, "Department", name(source.get("department")));
    add(course, "Description", value(info, "description"));
    add(course, "Prerequisites", value(info, "prerequisitesText"));
    add(course, "Corequisites", value(info, "corequisitesText"));
    add(course, "Exclusions", value(info, "exclusionsText"));
    add(course, "Recommended preparation", value(info, "recommendedPreparation"));
    add(course, "Credit weight", range(value(source, "minCredit"), value(source, "maxCredit")));
    add(course, "Level of instruction", value(info, "levelOfInstruction"));
    add(course, "Calendar section", list(info, "publicationSections"));
    add(course, "Breadth requirements", list(info, "breadthRequirements"));
    add(course, "Distribution requirements", list(info, "distributionRequirements"));
    for (JsonElement group : elements(source, "breadths")) {
      JsonObject entry = object(group);
      for (JsonElement element : elements(entry, "breadthTypes")) {
        JsonObject type = object(element);
        add(course, name(entry.get("org")) + " requirement", value(type, "description"));
      }
    }
    add(course, "Calendar note", value(info, "note"));
    notes(course, source);
    Map<String, List<Field>> sections = new HashMap<>();
    Set<String> asynchronous = new HashSet<>();
    for (JsonElement element : elements(source, "sections")) {
      JsonObject section = object(element);
      List<Field> fields = new ArrayList<>();
      add(fields, "Section type", value(section, "type"));
      add(fields, "Section title", value(section, "subTitle"));
      List<String> people = new ArrayList<>();
      for (JsonElement item : elements(section, "instructors")) {
        JsonObject person = object(item);
        String fullName = (value(person, "firstName") + " " + value(person, "lastName")).strip();
        if (!fullName.isEmpty()) {
          people.add(fullName);
        }
      }
      add(fields, "Instructor", people.isEmpty() ? "Not published" : String.join(", ", people));
      List<JsonElement> modes = elements(section, "deliveryModes");
      for (JsonElement mode : modes) {
        JsonObject item = object(mode);
        String session = value(item, "session");
        add(
            fields,
            "Delivery" + (modes.size() > 1 ? " (" + session + ")" : ""),
            delivery(value(item, "mode")));
      }
      String sectionName = value(section, "name");
      if (!modes.isEmpty()
          && modes.stream().allMatch(mode -> "ASYNC".equals(value(object(mode), "mode")))) {
        asynchronous.add(sectionName);
      }
      availability(fields, section);
      notes(fields, section);
      for (JsonElement item : elements(section, "enrolmentControls")) {
        JsonObject group = object(item);
        List<String> limits = new ArrayList<>();
        for (var attribute : group.entrySet()) {
          if (GROUPS.containsKey(attribute.getKey())) {
            String text = name(attribute.getValue());
            if (!text.isBlank() && !text.equals("*") && !text.equalsIgnoreCase("All")) {
              limits.add(GROUPS.get(attribute.getKey()) + " — " + text);
            }
          }
        }
        String quantity = value(group, "quantity");
        add(
            fields,
            "Enrolment group " + value(group, "sequence"),
            (limits.isEmpty() ? "All groups" : String.join(", ", limits))
                + (quantity.isEmpty() ? "" : " (listed capacity " + quantity + ")"));
      }
      for (JsonElement item : elements(section, "meetingTimes")) {
        JsonObject building = object(object(item).get("building"));
        String url = value(building, "buildingUrl");
        if (!url.isBlank()) {
          Field map = new Field("Building map " + value(building, "buildingCode"), url);
          if (!fields.contains(map)) {
            fields.add(map);
          }
        }
      }
      sections.put(sectionName, fields);
    }
    return new CourseDetails(course, sections, asynchronous);
  }

  private static String delivery(String code) {
    return switch (code) {
      case "INPER" -> "In person";
      case "HYBR" -> "Hybrid";
      case "SYNC" -> "Online synchronous";
      case "ASYNC" -> "Online asynchronous";
      default -> code;
    };
  }

  private static void availability(List<Field> fields, JsonObject section) {
    Integer current = count(section, "currentEnrolment");
    Integer maximum = count(section, "maxEnrolment");
    boolean unlimited = "Y".equals(value(section, "openLimitInd"));
    String spaces =
        unlimited
            ? "Open enrolment limit"
            : current == null || maximum == null
                ? "Space count not published"
                : Math.max(0, maximum - current) + " spaces";
    add(
        fields,
        "Availability",
        spaces
            + (current == null ? "" : " · " + current + " enrolled")
            + (maximum == null || unlimited ? "" : " · capacity " + maximum));
    String flag = value(section, "waitlistInd");
    String wait =
        switch (flag) {
          case "Y" -> "Offered";
          case "N" -> "Not offered";
          default -> "Not published";
        };
    Integer waiting = count(section, "currentWaitlist");
    add(fields, "Waitlist", wait + (waiting == null ? "" : " · " + waiting + " on the waitlist"));
    String control = value(section, "enrolmentInd");
    String meaning =
        switch (control) {
          case "P", "P*" -> "Priority enrolment";
          case "E" -> "Enrol through the department";
          case "A" -> "Departmental approval required";
          case "AP" -> "Approval and priority enrolment";
          case "R", "R1", "R2", "R1*" -> "Restricted to designated student groups";
          case "AR", "AR1", "AR2" -> "Restricted enrolment with approval";
          case "RP", "RP*" -> "Restricted and priority enrolment";
          default -> "";
        };
    add(fields, "Enrolment indicator", control + (meaning.isEmpty() ? "" : " — " + meaning));
  }

  private static Integer count(JsonObject source, String key) {
    try {
      int n = Integer.parseInt(value(source, key));
      return n < 0 ? null : n;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static String range(String lo, String hi) {
    if (lo.isBlank()) {
      return hi;
    }
    return hi.isBlank() || hi.equals(lo) ? lo : lo + "–" + hi;
  }

  private static void notes(List<Field> rows, JsonObject source) {
    for (JsonElement item : elements(source, "notes")) {
      JsonObject note = object(item);
      String label = value(note, "name");
      add(rows, label.isBlank() ? "Note" : label, value(note, "content"));
    }
  }

  private static void add(List<Field> rows, String label, String text) {
    if (!text.isBlank()) {
      rows.add(new Field(label, text));
    }
  }

  private static List<JsonElement> elements(JsonObject source, String key) {
    JsonElement v = source.get(key);
    return v != null && v.isJsonArray() ? v.getAsJsonArray().asList() : List.of();
  }

  private static String list(JsonObject source, String key) {
    return String.join(
        ", ", elements(source, key).stream().map(PublishedDetailsMapper::name).toList());
  }

  private static String name(JsonElement value) {
    if (value != null && value.isJsonObject()) {
      String label = value(value.getAsJsonObject(), "name");
      return label.isBlank() ? value(value.getAsJsonObject(), "code") : label;
    }
    return value != null && value.isJsonPrimitive() ? plain(value.getAsString()) : "";
  }

  private static JsonObject object(JsonElement item) {
    return item != null && item.isJsonObject() ? item.getAsJsonObject() : new JsonObject();
  }

  private static String value(JsonObject source, String key) {
    JsonElement v = source.get(key);
    return v != null && v.isJsonPrimitive() ? plain(v.getAsString()) : "";
  }

  private static String plain(String source) {
    String result = source;
    if (source.indexOf('<') >= 0) {
      result = TAGS.matcher(BREAKS.matcher(source).replaceAll("\n")).replaceAll("");
    }
    if (result.indexOf('&') >= 0) {
      result =
          ENTITIES
              .matcher(result)
              .replaceAll(
                  match -> {
                    try {
                      String digits = match.group(1);
                      int code =
                          digits.startsWith("x")
                              ? Integer.parseInt(digits.substring(1), 16)
                              : Integer.parseInt(digits);
                      return java.util.regex.Matcher.quoteReplacement(Character.toString(code));
                    } catch (IllegalArgumentException ex) {
                      return match.group();
                    }
                  })
              .replace("&nbsp;", " ")
              .replace("&quot;", "\"")
              .replace("&apos;", "'")
              .replace("&lt;", "<")
              .replace("&gt;", ">")
              .replace("&amp;", "&");
    }
    return result.replace('\u00a0', ' ').strip();
  }
}
