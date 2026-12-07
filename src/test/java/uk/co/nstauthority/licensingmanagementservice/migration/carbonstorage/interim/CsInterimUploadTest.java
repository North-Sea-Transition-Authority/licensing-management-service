package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CsInterimUploadTest {

  @Test
  void organisationNameByRegisteredNumber() {
    var finalised = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2020/1/1")
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber("00000001").name("Licensee A Limited").build())
        .explorationOperators(CsPartyTestUtil.newBuilder().registeredNumber("00000001").name("Licensee A Ltd").build())
        .storageOperators(CsPartyTestUtil.newBuilder().registeredNumber("00000002").name("Operator B Limited").build())
        .build();
    var pendingInChanges = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2024/1/1")
        .transactionStatus("Pending")
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber("00000003").name("Licensee C Limited").build())
        .build();
    var pendingInCaseTracker = CsChangeRowTestUtil.newBuilder()
        .changeId("CS/2024/2/1")
        .licensees(CsPartyTestUtil.newBuilder().registeredNumber("00000004").name("Licensee D Limited").build())
        .build();
    var upload = CsInterimUploadTestUtil.newBuilder()
        .changes(finalised, pendingInChanges, pendingInCaseTracker)
        .cases(CsCaseTestUtil.newBuilder()
            .changeId("CS/2024/2/1")
            .licenceReference(pendingInCaseTracker.licenceReference())
            .status("Pending")
            .executionDate(null)
            .build())
        .build();

    var result = upload.organisationNameByRegisteredNumber();

    assertThat(result).isEqualTo(Map.of(
        "00000001", "Licensee A Limited",
        "00000002", "Operator B Limited"
    ));
  }
}
