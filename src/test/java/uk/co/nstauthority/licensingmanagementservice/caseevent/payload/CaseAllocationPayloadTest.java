package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.util.EnergyPortalUserTestUtil;

class CaseAllocationPayloadTest {

  @Test
  void details() {
    var steward = EnergyPortalUserTestUtil.newBuilder()
        .withWebUserAccountId(30L)
        .withForename("John")
        .withSurname("Steward")
        .withEmailAddress("john.steward@example.com")
        .buildJson();
    var context = new CaseEventDisplayContext(Map.of(WebUserAccountId.from(30L), steward));

    var result = new CaseAllocationPayload(30L).details(context);

    assertThat(result).containsExactly(
        entry(CaseAllocationPayload.ALLOCATED_TO_KEY, "John Steward (john.steward@example.com)")
    );
  }

  @Test
  void referencedWuaIds_whenAllocatedUser_thenAllocatedUser() {
    var result = new CaseAllocationPayload(30L).referencedWuaIds();

    assertThat(result).containsExactly(30L);
  }

  @Test
  void referencedWuaIds_whenNoAllocatedUser_thenEmpty() {
    var result = new CaseAllocationPayload(null).referencedWuaIds();

    assertThat(result).isEmpty();
  }
}
