package dataaccess.walking;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import domain.CampusBuilding;
import domain.WalkingRoute;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import usecase.walkingtime.WalkingRouteGateway;

/**
 * Reads walking estimates from the saved {@code walking.json} file.
 *
 * <p>The file stores one row per pair of buildings. Walking is treated as symmetric, so a route is
 * found in either direction and returned in the direction that was asked for.
 */
public final class JsonWalkingRouteGateway implements WalkingRouteGateway {
  /** The repository path of the saved walking estimates. */
  public static final Path DEFAULT_FILE = Path.of("reference", "timetable-data", "walking.json");

  private static final int SCHEMA_VERSION = 1;
  private static final String PROFILE = "walking";

  private final Map<String, WalkingRoute> routes = new HashMap<>();

  /**
   * Reads every walking route from JSON text.
   *
   * @param json the walking data; the caller closes it
   * @throws WalkingDataException if the JSON is malformed or uses another schema version
   */
  public JsonWalkingRouteGateway(Reader json) {
    try {
      JsonObject root = JsonParser.parseReader(json).getAsJsonObject();
      if (root.get("schemaVersion").getAsInt() != SCHEMA_VERSION) {
        throw new WalkingDataException("Unsupported walking data version.", null);
      }
      for (JsonElement element : root.getAsJsonArray("routes")) {
        add(element.getAsJsonObject());
      }
    } catch (JsonParseException | IllegalStateException | NullPointerException
        | UnsupportedOperationException | IllegalArgumentException exception) {
      throw new WalkingDataException("The walking data could not be read.", exception);
    }
  }

  /**
   * Reads walking routes from a file.
   *
   * @param file the walking data file, normally {@link #DEFAULT_FILE}
   * @return a gateway backed by that file
   * @throws WalkingDataException if the file cannot be opened or read
   */
  public static JsonWalkingRouteGateway fromFile(Path file) {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      return new JsonWalkingRouteGateway(reader);
    } catch (IOException exception) {
      throw new WalkingDataException("The walking data file could not be opened.", exception);
    }
  }

  /**
   * Returns how many building pairs have an estimate.
   *
   * @return the number of saved routes
   */
  public int size() {
    return routes.size();
  }

  @Override
  public Optional<WalkingRoute> findRoute(CampusBuilding from, CampusBuilding to) {
    WalkingRoute saved = routes.get(pairKey(from, to));
    if (saved == null) {
      return Optional.empty();
    }
    return Optional.of(saved.from().equals(from) ? saved : saved.reversed());
  }

  private void add(JsonObject row) {
    if (!row.get("profile").getAsString().equals(PROFILE)) {
      return;
    }
    WalkingRoute route =
        new WalkingRoute(
            CampusBuilding.fromKey(row.get("from").getAsString()),
            CampusBuilding.fromKey(row.get("to").getAsString()),
            row.get("minutes").getAsInt(),
            row.get("distanceMeters").getAsInt());
    routes.put(pairKey(route.from(), route.to()), route);
  }

  // The same key for both directions, so one saved row answers A to B and B to A.
  private static String pairKey(CampusBuilding first, CampusBuilding second) {
    String a = first.key();
    String b = second.key();
    return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
  }
}
