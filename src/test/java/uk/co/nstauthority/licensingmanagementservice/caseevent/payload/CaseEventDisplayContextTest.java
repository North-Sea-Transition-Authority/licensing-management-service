package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.util.EnergyPortalUserTestUtil;

class CaseEventDisplayContextTest {

  @Test
  void userDisplayText_whenUserFound_thenNameAndEmail() {
    var user = EnergyPortalUserTestUtil.newBuilder()
        .withWebUserAccountId(10L)
        .withForename("John")
        .withSurname("Steward")
        .withEmailAddress("john.steward@example.com")
        .buildJson();
    var context = new CaseEventDisplayContext(Map.of(WebUserAccountId.from(10L), user));

    var result = context.userDisplayText(10L);

    assertThat(result).isEqualTo("John Steward (john.steward@example.com)");
  }

  @Test
  void userDisplayText_whenUserNotFound_thenNull() {
    var context = new CaseEventDisplayContext(Map.of());

    var result = context.userDisplayText(10L);

    assertThat(result).isNull();
  }
}
