package uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestSummaryService;

@Service
public class OverviewTabService {

  private final FurtherInformationRequestSummaryService furtherInformationRequestSummaryService;

  public OverviewTabService(FurtherInformationRequestSummaryService furtherInformationRequestSummaryService) {
    this.furtherInformationRequestSummaryService = furtherInformationRequestSummaryService;
  }

  public OverviewTabs getOverviewTabs(UUID applicationId, boolean isRegulator, List<OverviewTab> applicationTabs) {
    var furtherInformationRequestCards = furtherInformationRequestSummaryService
        .getSummaryCardsLatestFirst(applicationId, !isRegulator);

    var availableTabs = new ArrayList<>(applicationTabs);
    if (!furtherInformationRequestCards.isEmpty()) {
      availableTabs.add(OverviewTab.FURTHER_INFORMATION_REQUESTS);
    }
    if (isRegulator) {
      availableTabs.add(OverviewTab.CASE_EVENTS);
    }

    return new OverviewTabs(List.copyOf(availableTabs), furtherInformationRequestCards);
  }
}
