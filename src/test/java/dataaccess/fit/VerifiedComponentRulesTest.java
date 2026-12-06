package dataaccess.fit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dataaccess.catalog.JsonCatalogLoader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class VerifiedComponentRulesTest {
  @Test
  void exactEvidenceIsRequiredAndChangedNotesLinksOrSectionsInvalidateIt() throws Exception {
    JsonObject original =
        JsonParser.parseString(Files.readString(Path.of("examples/fit-courses.json")))
            .getAsJsonArray()
            .get(1)
            .getAsJsonObject();
    assertTrue(VerifiedComponentRules.resolve(original).verified());
    for (String field : java.util.List.of("notes", "primaryTeachMethod", "sections", "id")) {
      JsonObject changed = original.deepCopy();
      changed.remove(field);
      assertFalse(VerifiedComponentRules.resolve(changed).verified(), field);
    }
    JsonObject reordered = original.deepCopy();
    java.util.Collections.reverse(reordered.getAsJsonArray("sections").asList());
    assertTrue(VerifiedComponentRules.resolve(reordered).verified());
    JsonObject changed = original.deepCopy();
    changed
        .getAsJsonArray("sections")
        .get(1)
        .getAsJsonObject()
        .add("linkedMeetingSections", new JsonArray());
    assertFalse(VerifiedComponentRules.resolve(changed).verified());
  }

  @Test
  void changedMeetingTimesAreMappedFreshAndDoNotReuseOldSchedule() throws Exception {
    JsonArray courses =
        JsonParser.parseString(Files.readString(Path.of("examples/fit-courses.json")))
            .getAsJsonArray();
    JsonObject first = courses.get(0).getAsJsonObject();
    first
        .getAsJsonArray("sections")
        .get(0)
        .getAsJsonObject()
        .getAsJsonArray("meetingTimes")
        .get(0)
        .getAsJsonObject()
        .getAsJsonObject("start")
        .addProperty("millisofday", 9 * 3600000);
    domain.CourseOffering mapped =
        new JsonCatalogLoader().load(new StringReader(courses.toString())).get(0);
    assertTrue(mapped.requirements().verified());
    assertEquals(java.time.LocalTime.of(9, 0), mapped.sections().get(0).meetings().get(0).start());
  }
}
