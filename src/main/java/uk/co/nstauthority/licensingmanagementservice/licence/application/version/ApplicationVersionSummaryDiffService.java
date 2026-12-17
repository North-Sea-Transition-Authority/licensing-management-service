package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import java.util.List;
import java.util.Optional;
import org.hibernate.Hibernate;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffMode;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummaryDiffService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummarySectionDiff;

/**
 * Diffs the summary of an application version against the version before it. Subclasses only supply the application
 * type's detail class and summary sections.
 */
public abstract class ApplicationVersionSummaryDiffService<D extends ApplicationDetail> {

  private final Class<D> detailClass;
  private final SummaryDiffService summaryDiffService;
  private final SummarySectionsProvider<D> sectionsProvider;

  protected ApplicationVersionSummaryDiffService(
      Class<D> detailClass,
      SummaryDiffService summaryDiffService,
      SummarySectionsProvider<D> sectionsProvider
  ) {
    this.detailClass = detailClass;
    this.summaryDiffService = summaryDiffService;
    this.sectionsProvider = sectionsProvider;
  }

  /**
   * Empty when no diff was requested or the current version is the first viewable version.
   */
  public Optional<List<SummarySectionDiff>> diffWithPrevious(
      D currentDetail,
      ApplicationVersions versions,
      DiffMode diffMode,
      ServiceUserDetail user
  ) {
    if (diffMode != DiffMode.DIFF_WITH_PREVIOUS) {
      return Optional.empty();
    }

    return versions.previousDetail()
        .map(previous -> detailClass.cast(Hibernate.unproxy(previous)))
        .map(previous -> diff(previous, currentDetail, user));
  }

  public List<SummarySectionDiff> diff(D oldDetail, D newDetail, ServiceUserDetail user) {
    return summaryDiffService.diff(
        sectionsProvider.getSummarySections(oldDetail, user),
        sectionsProvider.getSummarySections(newDetail, user)
    );
  }
}
