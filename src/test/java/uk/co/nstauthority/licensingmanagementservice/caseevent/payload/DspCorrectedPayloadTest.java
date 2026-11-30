package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DspCorrectedPayloadTest {

  @Test
  void fileIdsByLabel() {
    var replacedFileIds = List.of(UUID.randomUUID());
    var correctedFileIds = List.of(UUID.randomUUID());

    var result = new DspCorrectedPayload(replacedFileIds, correctedFileIds).fileIdsByLabel();

    assertThat(result).containsExactly(
        entry(DspCorrectedPayload.REPLACED_DSP_KEY, replacedFileIds),
        entry(DspCorrectedPayload.CORRECTED_DSP_KEY, correctedFileIds)
    );
  }
}
