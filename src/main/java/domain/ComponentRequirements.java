package domain;

import java.util.List;
import java.util.Objects;

/** Verified component requirements for one offering; absent evidence never implies completeness. */
public record ComponentRequirements(
    boolean verified, List<String> requiredMethods, List<String> optionalMethods, String source) {
  /** Copies the method lists and rejects ambiguous declarations. */
  public ComponentRequirements {
    requiredMethods = List.copyOf(requiredMethods);
    optionalMethods = List.copyOf(optionalMethods);
    Objects.requireNonNull(source, "source");
    if ((verified && (requiredMethods.isEmpty() || source.isBlank()))
        || requiredMethods.stream().anyMatch(String::isBlank)
        || optionalMethods.stream().anyMatch(String::isBlank)
        || requiredMethods.stream().distinct().count() != requiredMethods.size()
        || optionalMethods.stream().distinct().count() != optionalMethods.size()
        || requiredMethods.stream().anyMatch(optionalMethods::contains)) {
      throw new IllegalArgumentException(
          "Component rules need distinct methods and source evidence.");
    }
  }

  /** Returns an unresolved rule rather than guessing from the available section types. */
  public static ComponentRequirements unknown() {
    return new ComponentRequirements(false, List.of(), List.of(), "Requirements not verified");
  }
}
