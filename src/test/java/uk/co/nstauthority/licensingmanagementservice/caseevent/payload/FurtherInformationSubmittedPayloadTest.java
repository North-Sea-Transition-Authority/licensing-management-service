package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FurtherInformationSubmittedPayloadTest {

  @Test
  void details() {
    var payload = new FurtherInformationSubmittedPayload("Here is the detail", List.of());

    var result = payload.details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(
        entry(FurtherInformationSubmittedPayload.RESPONSE_DETAILS_KEY, "Here is the detail")
    );
  }

  @Test
  void fileIdsByLabel() {
    var fileIds = List.of(UUID.randomUUID(), UUID.randomUUID());

    var result = new FurtherInformationSubmittedPayload("Here is the detail", fileIds).fileIdsByLabel();

    assertThat(result).containsExactly(entry(FurtherInformationSubmittedPayload.SUPPORTING_DOCUMENTS_KEY, fileIds));
  }

  @Test
  void furtherInformationSubmittedPayload_whenFileIdsNull_thenEmptyList() {
    var payload = new FurtherInformationSubmittedPayload("Here is the detail", null);

    assertThat(payload.fileIds()).isEmpty();
  }
}
