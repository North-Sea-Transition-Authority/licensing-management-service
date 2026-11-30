package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;

public record CaseEventDisplayContext(Map<WebUserAccountId, EnergyPortalUserJson> usersByWuaId) {

  public String userDisplayText(Long wuaId) {
    var user = usersByWuaId.get(WebUserAccountId.from(wuaId));
    if (user == null) {
      return null;
    }

    return "%s (%s)".formatted(user.displayName(), user.emailAddress());
  }
}
