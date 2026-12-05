package domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A building on one U of T campus, such as BA (Bahen Centre) on St. George.
 *
 * <p>Building codes are only unique within a campus, so the campus is part of the identity. The
 * walking data uses keys such as {@code St. George:BA}.
 *
 * @param campus the campus name exactly as the catalogue spells it, for example "St. George"
 * @param code the building code, for example "BA"
 */
public record CampusBuilding(String campus, String code) {
  private static final Pattern CODE = Pattern.compile("[A-Z0-9]{2,4}");

  /** Requires a campus and a building code in the catalogue's format. */
  public CampusBuilding {
    Objects.requireNonNull(campus, "campus");
    Objects.requireNonNull(code, "code");
    if (campus.isBlank() || !CODE.matcher(code).matches()) {
      throw new IllegalArgumentException("A building needs a campus and a 2–4 character code.");
    }
  }

  /**
   * Finds the building a meeting takes place in.
   *
   * <p>Meeting locations look like "BA 1130" or just "BA". A blank location, an online activity, or
   * any text that is not a building code gives no building, so no walk is ever guessed.
   *
   * @param campus the offering's campus
   * @param location the meeting's location text
   * @return the building, or empty when the location does not name one
   */
  public static Optional<CampusBuilding> fromLocation(String campus, String location) {
    if (campus == null || campus.isBlank() || location == null || location.isBlank()) {
      return Optional.empty();
    }
    String firstWord = location.strip().split("\\s+")[0].toUpperCase(Locale.ROOT);
    if (!CODE.matcher(firstWord).matches()) {
      return Optional.empty();
    }
    return Optional.of(new CampusBuilding(campus.strip(), firstWord));
  }

  /**
   * Reads a key in the walking data's format, such as {@code St. George:BA}.
   *
   * @param key the campus name, a colon, and the building code
   * @return the building
   * @throws IllegalArgumentException if the key is not in that format
   */
  public static CampusBuilding fromKey(String key) {
    Objects.requireNonNull(key, "key");
    int colon = key.lastIndexOf(':');
    if (colon <= 0 || colon == key.length() - 1) {
      throw new IllegalArgumentException("Expected Campus:CODE but got \"" + key + "\".");
    }
    return new CampusBuilding(key.substring(0, colon), key.substring(colon + 1));
  }

  /**
   * Returns this building's key in the walking data's format.
   *
   * @return for example {@code St. George:BA}
   */
  public String key() {
    return campus + ":" + code;
  }

  /**
   * Reports whether both buildings are on the same campus. Walks between campuses are not
   * estimated.
   *
   * @param other another building
   * @return true if the campus names match
   */
  public boolean sameCampusAs(CampusBuilding other) {
    return campus.equals(other.campus());
  }
}
