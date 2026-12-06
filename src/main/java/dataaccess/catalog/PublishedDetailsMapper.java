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
import usecase.coursedetails.PublishedText;

/** Extracts optional display fields from both the live response and snapshots of that response. */
final class PublishedDetailsMapper {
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

  static CourseDetails read(JsonObject source, JsonElement divisionalIndicators) {
    List<Field> course = new ArrayList<>();
    JsonObject info = object(source.get("cmCourseInfo"));
    add(course, "Faculty or division", name(source.get("faculty")));
    add(course, "Calendar division", value(info, "division"));
    add(course, "Department", name(source.get("department")));
    add(course, "Associated academic unit", name(source.get("coSec")));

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
    final String facultyCode = value(object(source.get("faculty")), "code");
    Map<String, String> explanations = new HashMap<>();
    for (JsonElement entry : elements(object(divisionalIndicators), facultyCode)) {
      JsonObject indicator = object(entry);
      String wording = value(indicator, "name");
      if (!wording.isBlank()) {
        explanations.put(value(indicator, "code"), wording);
      }
    }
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
      availability(fields, section, facultyCode, explanations);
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
        JsonObject meeting = object(item);
        JsonObject building = object(meeting.get("building"));
        String code = value(building, "buildingCode");
        String room = value(building, "buildingRoomNumber") + value(building, "buildingRoomSuffix");
        if (room.isEmpty() && physicalMeeting(modes, value(meeting, "sessionCode"))) {
          Field guidance =
              new Field(
                  code.isEmpty() ? "Room" : "Room in " + code, "Room not published. Check ACORN.");
          if (!fields.contains(guidance)) {
            fields.add(guidance);
          }
        }
        String url = value(building, "buildingUrl");
        if (!url.isBlank()) {
          Field map = new Field("Building map " + code, url);
          if (!fields.contains(map)) {
            fields.add(map);
          }
        }
      }
      sections.put(sectionName, fields);
    }
    return new CourseDetails(course, sections, asynchronous);
  }

  private static boolean physicalMeeting(List<JsonElement> modes, String session) {
    return modes.stream()
        .map(PublishedDetailsMapper::object)
        .filter(
            mode ->
                session.isEmpty()
                    || value(mode, "session").isEmpty()
                    || value(mode, "session").equals(session))
        .map(mode -> value(mode, "mode"))
        .anyMatch(mode -> mode.equals("INPER") || mode.equals("HYBR"));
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

  private static void availability(
      List<Field> fields,
      JsonObject section,
      String facultyCode,
      Map<String, String> explanations) {
    Integer current = count(section, "currentEnrolment");
    Integer maximum = count(section, "maxEnrolment");
    String limit = value(section, "openLimitInd");
    String spaces;
    if ("C".equals(limit)) {
      spaces = "Closed to enrolment";
    } else if ("Y".equals(value(section, "cancelInd"))) {
      spaces = "Section cancelled";
    } else if ("Y".equals(limit)) {
      spaces = "Open enrolment limit";
    } else if (current == null || maximum == null) {
      spaces = "Space count not published";
    } else {
      int remaining = Math.max(0, maximum - current);
      spaces = remaining + (remaining == 1 ? " space" : " spaces");
    }
    add(
        fields,
        "Availability",
        spaces
            + (current == null ? "" : " · " + current + " enrolled")
            + (maximum == null ? "" : " · capacity " + maximum));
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
    if (!control.isBlank()) {
      String meaning = explanations.getOrDefault(control, controlLabel(control, facultyCode));
      add(fields, "Enrolment indicator", control + (meaning.isEmpty() ? "" : " — " + meaning));
    }
  }

  // Some saved course arrays include an indicator code without the division's published text.
  private static String controlLabel(String control, String facultyCode) {
    return switch (control) {
      case "P" -> "Priority enrolment";
      case "P*" -> "Priority enrolment with group-specific allocations or waitlists";
      case "E" ->
          switch (facultyCode) {
            case "FPEH", "MUSIC" -> "Enrol through the faculty registrar";
            case "ARTSC", "ERIN" -> "Request enrolment through the department";
            default -> "Enrolment through ACORN is unavailable; check the course instructions";
          };
      case "C" ->
          facultyCode.equals("MUSIC")
              ? "Final enrolment is confirmed after an audition or interview"
              : "";
      case "AE" -> facultyCode.equals("FPEH") ? "Enrol through the KPE Registrar’s Office" : "";
      case "A" -> "Departmental approval required";
      case "AP" -> "Approval and priority enrolment";
      case "R", "R1" -> "Restricted to designated student groups";
      case "R1*" -> "Restricted enrolment with group-specific allocations or waitlists";
      case "R2", "R2*" -> "Restricted groups gain access at different times";
      case "AR", "AR1", "AR2" -> "Restricted enrolment with approval";
      case "RP" -> "Restricted groups have priority enrolment";
      case "RP*" -> "Priority enrolment with approval for designated groups";
      default -> "";
    };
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
    return value != null && value.isJsonPrimitive() ? PublishedText.plain(value.getAsString()) : "";
  }

  private static JsonObject object(JsonElement item) {
    return item != null && item.isJsonObject() ? item.getAsJsonObject() : new JsonObject();
  }

  private static String value(JsonObject source, String key) {
    JsonElement v = source.get(key);
    return v != null && v.isJsonPrimitive() ? PublishedText.plain(v.getAsString()) : "";
  }
}
