package domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Published catalogue details that accompany an offering and its individual sections. */
public record CourseDetails(List<Field> course, Map<String, List<Field>> sections,
                            Set<String> asynchronousSections) {
  /** Copies each list so a later catalogue refresh cannot change an open detail view. */
  public CourseDetails {
    course = List.copyOf(course);
    Map<String, List<Field>> copy = new LinkedHashMap<>();
    sections.forEach((name, fields) -> copy.put(name, List.copyOf(fields)));
    sections = Map.copyOf(copy);
    asynchronousSections = Set.copyOf(asynchronousSections);
  }

  /** Details for an offering with no supplementary source fields. */
  public static CourseDetails empty() {
    return new CourseDetails(List.of(), Map.of(), Set.of());
  }

  /** A source value with a readable label. Both are plain text. */
  public record Field(String label, String value) {}
}
