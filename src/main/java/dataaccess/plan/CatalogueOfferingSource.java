package dataaccess.plan;

import domain.CourseOffering;
import domain.SavedSection;
import java.util.Objects;
import java.util.Optional;
import usecase.common.CatalogAccessException;
import usecase.common.CatalogueScope;
import usecase.openplan.SavedOfferingSource;
import usecase.searchcourses.CourseCatalog;
import usecase.viewtimetable.OfferingLookup;

/**
 * Finds a saved section's offering in the loaded catalogue, fetching it again when needed.
 *
 * <p>An offline catalogue already holds every offering, so the first lookup answers. The live
 * catalogue only knows offerings it has fetched in this run, so after a restart this adapter runs
 * the same scoped code search the student ran before. That search also makes the offering
 * available to the weekly grid, which reads the same {@link OfferingLookup}.
 */
public final class CatalogueOfferingSource implements SavedOfferingSource {
  private final OfferingLookup lookup;
  private final CourseCatalog catalog;

  /**
   * Creates the adapter.
   *
   * @param lookup the lookup shared with the timetable use cases
   * @param catalog the catalogue used to fetch an offering again by code and scope
   */
  public CatalogueOfferingSource(OfferingLookup lookup, CourseCatalog catalog) {
    this.lookup = Objects.requireNonNull(lookup, "lookup");
    this.catalog = Objects.requireNonNull(catalog, "catalog");
  }

  @Override
  public Optional<CourseOffering> find(SavedSection saved) throws CatalogAccessException {
    String offeringId = saved.selection().offeringId();
    Optional<CourseOffering> loaded = lookup.findById(offeringId);
    if (loaded.isPresent() || !saved.hasCourseCode() || !saved.hasCatalogueScope()) {
      return loaded;
    }
    CatalogueScope scope =
        new CatalogueScope(saved.catalogueSession(), saved.catalogueDivision());
    for (CourseOffering offering : catalog.findByCode(saved.courseCode(), scope)) {
      if (offering.id().equals(offeringId)) {
        return lookup.findById(offeringId).or(() -> Optional.of(offering));
      }
    }
    return Optional.empty();
  }
}
