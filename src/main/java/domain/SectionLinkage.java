package domain;

import java.util.List;

/** Interprets the catalogue's explicit section links within one offering. */
public final class SectionLinkage {
  private SectionLinkage() {}

  /**
   * Returns true only when published alternatives explicitly rule out this pair in either
   * direction.
   */
  public static boolean incompatible(CourseOffering offering, Section first, Section second) {
    return !first.teachingMethod().equals(second.teachingMethod())
        && (excludes(offering, first, second) || excludes(offering, second, first));
  }

  private static boolean excludes(CourseOffering offering, Section source, Section other) {
    List<String> alternatives =
        source.linkedSections().stream()
            .filter(link -> link.teachingMethod().equals(other.teachingMethod()))
            .map(link -> link.teachingMethod() + link.sectionNumber())
            .toList();
    return !alternatives.isEmpty()
        && !alternatives.contains(other.name())
        && alternatives.stream().allMatch(name -> offering.findSection(name).isPresent());
  }
}
