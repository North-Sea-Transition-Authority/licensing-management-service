package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DspAddendumUploadedPayloadTest {

  @Test
  void fileIdsByLabel() {
    var fileIds = List.of(UUID.randomUUID());

    var result = new DspAddendumUploadedPayload(fileIds).fileIdsByLabel();

    assertThat(result).containsExactly(entry(DspAddendumUploadedPayload.DSP_ADDENDUM_KEY, fileIds));
  }
}
