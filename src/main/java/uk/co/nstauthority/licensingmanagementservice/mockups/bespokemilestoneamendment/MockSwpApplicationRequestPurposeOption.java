package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.Map;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup stand-in for {@code SwpApplicationRequestPurposeOption} with an AMEND_BESPOKE_MILESTONES option added. Only
 * the options a seaward production licence with phases sees are listed, so EXTEND_A_TERM is left out.
 */
enum MockSwpApplicationRequestPurposeOption implements Displayable {
  EXTEND_A_PHASE_OR_TERM("Extend a phase or term", 10),
  AMEND_THE_WORK_PROGRAMME("Amend the work programme", 30),
  AMEND_BESPOKE_MILESTONES("Amend bespoke milestones", 40);

  private final String displayName;
  private final int displayOrder;

  MockSwpApplicationRequestPurposeOption(String displayName, int displayOrder) {
    this.displayName = displayName;
    this.displayOrder = displayOrder;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }

  static Map<String, String> getOptions() {
    return DisplayableEnumOptionUtil.getDisplayableOptions(MockSwpApplicationRequestPurposeOption.class);
  }
}
