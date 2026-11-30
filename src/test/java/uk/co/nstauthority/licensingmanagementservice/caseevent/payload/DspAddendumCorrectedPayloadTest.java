package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DspAddendumCorrectedPayloadTest {

  @Test
  void fileIdsByLabel() {
    var replacedFileIds = List.of(UUID.randomUUID());
    var correctedFileIds = List.of(UUID.randomUUID());

    var result = new DspAddendumCorrectedPayload(replacedFileIds, correctedFileIds).fileIdsByLabel();

    assertThat(result).containsExactly(
        entry(DspAddendumCorrectedPayload.REPLACED_DSP_ADDENDUM_KEY, replacedFileIds),
        entry(DspAddendumCorrectedPayload.CORRECTED_DSP_ADDENDUM_KEY, correctedFileIds)
    );
  }
}
