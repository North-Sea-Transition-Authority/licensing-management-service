package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview;

import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionSummaryDiffService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.reviewandsubmit.LicenceScheduleSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummaryDiffService;

@Service
public class ScheduleWorkProgrammeApplicationSummaryDiffService
    extends ApplicationVersionSummaryDiffService<ScheduleWorkProgrammeApplicationDetail> {

  ScheduleWorkProgrammeApplicationSummaryDiffService(
      SummaryDiffService summaryDiffService,
      LicenceScheduleSummarySectionService summarySectionService
  ) {
    super(
        ScheduleWorkProgrammeApplicationDetail.class,
        summaryDiffService,
        summarySectionService
    );
  }
}
