package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ApplicationWithdrawnPayloadTest {

  @Test
  void details() {
    var payload = new ApplicationWithdrawnPayload("No longer needed");

    var result = payload.details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(
        entry(ApplicationWithdrawnPayload.WITHDRAWAL_REASON_KEY, "No longer needed")
    );
  }
}
