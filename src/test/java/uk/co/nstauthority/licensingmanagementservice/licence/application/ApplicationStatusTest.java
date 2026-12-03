package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ApplicationStatusTest {

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"DSP_UPLOADED", "DRAFT_DECISION", "ISSUE_DECISION"})
  void getDisplayNameForUser_whenRegulatorOnlyStatusAndNotRegulator_thenSubmitted(ApplicationStatus status) {
    assertThat(status.getDisplayNameForUser(false)).isEqualTo(ApplicationStatus.SUBMITTED.getDisplayName());
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"DSP_UPLOADED", "DRAFT_DECISION", "ISSUE_DECISION"})
  void getDisplayNameForUser_whenRegulatorOnlyStatusAndRegulator_thenOwnDisplayName(ApplicationStatus status) {
    assertThat(status.getDisplayNameForUser(true)).isEqualTo(status.getDisplayName());
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = {"DSP_UPLOADED", "DRAFT_DECISION", "ISSUE_DECISION"})
  void getDisplayStatusForUser_whenRegulatorOnlyStatus_thenSubmittedForNonRegulatorOnly(ApplicationStatus status) {
    assertThat(status.getDisplayStatusForUser(false)).isEqualTo(ApplicationStatus.SUBMITTED);
    assertThat(status.getDisplayStatusForUser(true)).isEqualTo(status);
  }

  @Test
  void getDisplayNameForUser_whenNotRegulatorOnlyStatus_thenOwnDisplayNameForAllUsers() {
    Arrays.stream(ApplicationStatus.values())
        .filter(status -> !status.isRegulatorOnly())
        .forEach(status -> {
          assertThat(status.getDisplayNameForUser(false)).isEqualTo(status.getDisplayName());
          assertThat(status.getDisplayNameForUser(true)).isEqualTo(status.getDisplayName());
        });
  }
}
