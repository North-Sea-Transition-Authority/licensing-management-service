package uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing;

import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;

public record OverviewTabs(
    List<OverviewTab> availableTabs,
    List<SummaryCard> furtherInformationRequestCards
) {

  public SummaryItem furtherInformationRequestsSummaryItem() {
    return new SummaryItem(OverviewTab.FURTHER_INFORMATION_REQUESTS.label(), furtherInformationRequestCards);
  }
}
