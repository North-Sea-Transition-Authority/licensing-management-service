package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview;

import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionSummaryDiffService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.reviewandsubmit.ContinuationSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummaryDiffService;

@Service
public class ContinuationApplicationSummaryDiffService
    extends ApplicationVersionSummaryDiffService<LicenceContinuationApplicationDetail> {

  ContinuationApplicationSummaryDiffService(
      SummaryDiffService summaryDiffService,
      ContinuationSummarySectionService summarySectionService
  ) {
    super(
        LicenceContinuationApplicationDetail.class,
        summaryDiffService,
        summarySectionService
    );
  }
}
