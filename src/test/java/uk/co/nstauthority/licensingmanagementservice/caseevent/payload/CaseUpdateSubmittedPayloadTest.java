package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CaseUpdateSubmittedPayloadTest {

  @Test
  void details() {
    var result = new CaseUpdateSubmittedPayload(2).details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(entry(CaseUpdateSubmittedPayload.VERSION_KEY, "2"));
  }
}
