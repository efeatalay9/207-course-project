package dataaccess.plan;

import domain.CourseOffering;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import usecase.common.CatalogAccessException;
import usecase.common.CatalogueScope;
import usecase.plan.CatalogueScopeLookup;
import usecase.searchcourses.CourseCatalog;

/**
 * Wraps a course catalogue and remembers which term and division found each offering.
 *
 * <p>Searches pass straight through to the wrapped catalogue. Save Plan reads the remembered
 * scope, so a plan built from live searches can fetch the same offerings again after a restart.
 */
public final class ScopeRecordingCourseCatalog implements CourseCatalog, CatalogueScopeLookup {
  private final CourseCatalog catalog;
  private final Map<String, CatalogueScope> scopes = new ConcurrentHashMap<>();

  /**
   * Creates the wrapper.
   *
   * @param catalog the catalogue that answers searches
   */
  public ScopeRecordingCourseCatalog(CourseCatalog catalog) {
    this.catalog = Objects.requireNonNull(catalog, "catalog");
  }

  @Override
  public List<CourseOffering> findByCode(String normalizedCode) throws CatalogAccessException {
    return catalog.findByCode(normalizedCode);
  }

  @Override
  public List<CourseOffering> findByCode(String normalizedCode, CatalogueScope scope)
      throws CatalogAccessException {
    List<CourseOffering> offerings = catalog.findByCode(normalizedCode, scope);
    if (scope != null) {
      for (CourseOffering offering : offerings) {
        scopes.put(offering.id(), scope);
      }
    }
    return offerings;
  }

  @Override
  public Optional<CatalogueScope> scopeOf(String offeringId) {
    return Optional.ofNullable(scopes.get(offeringId));
  }
}
