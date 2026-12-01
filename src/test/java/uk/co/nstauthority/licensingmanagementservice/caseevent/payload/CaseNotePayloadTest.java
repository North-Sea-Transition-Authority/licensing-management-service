package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CaseNotePayloadTest {

  @Test
  void details() {
    var payload = new CaseNotePayload("Spoke to the operator", List.of());

    var result = payload.details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(entry(CaseNotePayload.CASE_NOTE_KEY, "Spoke to the operator"));
  }

  @Test
  void fileIdsByLabel() {
    var fileIds = List.of(UUID.randomUUID(), UUID.randomUUID());

    var result = new CaseNotePayload("Spoke to the operator", fileIds).fileIdsByLabel();

    assertThat(result).containsExactly(entry(CaseNotePayload.CASE_NOTE_FILES_KEY, fileIds));
  }

  @Test
  void caseNotePayload_whenFileIdsNull_thenEmptyList() {
    var payload = new CaseNotePayload("Spoke to the operator", null);

    assertThat(payload.fileIds()).isEmpty();
  }
}
