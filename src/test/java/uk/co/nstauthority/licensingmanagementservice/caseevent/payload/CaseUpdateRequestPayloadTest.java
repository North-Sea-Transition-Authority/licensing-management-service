package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.time.LocalDate;
import java.time.Month;
import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;

class CaseUpdateRequestPayloadTest {

  @Test
  void details() {
    var deadline = LocalDate.of(2026, Month.DECEMBER, 1);
    var payload = new CaseUpdateRequestPayload(deadline, "Further information is needed");

    var result = payload.details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(
        entry(CaseUpdateRequestPayload.UPDATE_DEADLINE_KEY, DateFormatUtil.convertToDisplayText(deadline)),
        entry(CaseUpdateRequestPayload.UPDATE_REASON_KEY, "Further information is needed")
    );
  }
}
