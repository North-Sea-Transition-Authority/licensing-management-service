package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

class UploadDspFileUsageTest {

  private static final ScheduleWorkProgrammeApplication APPLICATION = ScheduleWorkProgrammeApplicationDetailTestUtil
      .builder()
      .build()
      .getScheduleWorkProgrammeApplication();

  @Test
  void fromApplication() {
    var result = UploadDspFileUsage.fromApplication(APPLICATION);

    var expected = new UploadDspFileUsage(
        APPLICATION.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER.getUsageType(),
        "final-decision-support-paper"
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void supersededFromApplication() {
    var result = UploadDspFileUsage.supersededFromApplication(APPLICATION);

    var expected = new UploadDspFileUsage(
        APPLICATION.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER.getUsageType(),
        "superseded-final-decision-support-paper"
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void addendumFromApplication() {
    var result = UploadDspFileUsage.addendumFromApplication(APPLICATION);

    var expected = new UploadDspFileUsage(
        APPLICATION.getId().toString(),
        FileUsageType.FINAL_DECISION_SUPPORT_PAPER_ADDENDUM.getUsageType(),
        "final-decision-support-paper-addendum"
    );
    assertThat(result).isEqualTo(expected);
  }
}
