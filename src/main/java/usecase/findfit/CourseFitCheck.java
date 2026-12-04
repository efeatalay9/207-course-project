package usecase.findfit;

import domain.CourseOffering;
import domain.SelectedSection;
import java.util.List;
import usecase.common.CatalogAccessException;

/** Replaceable, read-only combination checker shared with future scheduling use cases. */
@FunctionalInterface
public interface CourseFitCheck {
  /** Checks complete choices while preserving every selection in the supplied snapshot. */
  CourseFitResult check(CourseOffering offering, List<SelectedSection> selected)
      throws CatalogAccessException;
}
