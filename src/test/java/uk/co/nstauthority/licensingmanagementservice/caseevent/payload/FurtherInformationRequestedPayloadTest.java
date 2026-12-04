package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.time.LocalDate;
import java.time.Month;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;

@ExtendWith(MockitoExtension.class)
class FurtherInformationRequestedPayloadTest {

  @Test
  void details() {
    var deadline = LocalDate.of(2026, Month.DECEMBER, 1);
    var payload = new FurtherInformationRequestedPayload(deadline, "More detail is needed");

    var result = payload.details(new CaseEventDisplayContext(Map.of()));

    assertThat(result).containsExactly(
        entry(FurtherInformationRequestedPayload.REQUEST_DEADLINE_KEY, DateFormatUtil.convertToDisplayText(deadline)),
        entry(FurtherInformationRequestedPayload.REQUEST_REASON_KEY, "More detail is needed")
    );
  }
}
