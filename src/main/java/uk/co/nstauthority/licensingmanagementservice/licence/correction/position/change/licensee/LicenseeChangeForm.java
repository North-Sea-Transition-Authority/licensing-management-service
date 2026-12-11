package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.licensee;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public class LicenseeChangeForm {

  private List<String> joiningOrganisationIds;

  private String joiningOrganisationSelector;

  private List<String> withdrawingOrganisationIds;

  private String withdrawingOrganisationSelector;

  public List<String> getJoiningOrganisationIds() {
    return joiningOrganisationIds;
  }

  public LicenseeChangeForm setJoiningOrganisationIds(List<String> joiningOrganisationIds) {
    this.joiningOrganisationIds = normalise(joiningOrganisationIds);
    return this;
  }

  public String getJoiningOrganisationSelector() {
    return joiningOrganisationSelector;
  }

  public LicenseeChangeForm setJoiningOrganisationSelector(String joiningOrganisationSelector) {
    this.joiningOrganisationSelector = joiningOrganisationSelector;
    return this;
  }

  public List<String> getWithdrawingOrganisationIds() {
    return withdrawingOrganisationIds;
  }

  public LicenseeChangeForm setWithdrawingOrganisationIds(List<String> withdrawingOrganisationIds) {
    this.withdrawingOrganisationIds = normalise(withdrawingOrganisationIds);
    return this;
  }

  public String getWithdrawingOrganisationSelector() {
    return withdrawingOrganisationSelector;
  }

  public LicenseeChangeForm setWithdrawingOrganisationSelector(String withdrawingOrganisationSelector) {
    this.withdrawingOrganisationSelector = withdrawingOrganisationSelector;
    return this;
  }

  private static List<String> normalise(List<String> ids) {
    if (ids == null) {
      return List.of();
    }
    return ids.stream()
        .filter(Objects::nonNull)
        .flatMap(value -> Arrays.stream(value.split(",")))
        .map(String::trim)
        .filter(StringUtils::isNotBlank)
        .toList();
  }
}
