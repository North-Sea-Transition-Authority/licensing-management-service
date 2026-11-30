package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;

public record UploadDspFileUsage(
    String usageId,
    String usageType,
    String documentType
) implements ApplicationFileUsage {

  public static UploadDspFileUsage fromApplication(ScheduleWorkProgrammeApplication application) {
    return new UploadDspFileUsage(
        application.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER.getUsageType(),
        "final-decision-support-paper"
    );
  }

  public static UploadDspFileUsage supersededFromApplication(ScheduleWorkProgrammeApplication application) {
    return new UploadDspFileUsage(
        application.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER.getUsageType(),
        "superseded-final-decision-support-paper"
    );
  }

  public static UploadDspFileUsage supersededAddendumFromApplication(ScheduleWorkProgrammeApplication application) {
    return new UploadDspFileUsage(
        application.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER_ADDENDUM.getUsageType(),
        "superseded-final-decision-support-paper-addendum"
    );
  }

  public static UploadDspFileUsage addendumFromApplication(ScheduleWorkProgrammeApplication application) {
    return new UploadDspFileUsage(
        application.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER_ADDENDUM.getUsageType(),
        "final-decision-support-paper-addendum"
    );
  }
}
