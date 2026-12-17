package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;

/**
 * Builds the summary sections shown on an application overview, so versions of any application type can be diffed.
 */
public interface SummarySectionsProvider<D extends ApplicationDetail> {

  List<SummarySection> getSummarySections(D detail, ServiceUserDetail user);
}
