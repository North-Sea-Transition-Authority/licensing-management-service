package uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestSummaryService;

@Service
public class OverviewTabService {

  private final FurtherInformationRequestSummaryService furtherInformationRequestSummaryService;

  public OverviewTabService(FurtherInformationRequestSummaryService furtherInformationRequestSummaryService) {
    this.furtherInformationRequestSummaryService = furtherInformationRequestSummaryService;
  }

  public OverviewTabs getOverviewTabs(
      ApplicationDetail applicationDetail,
      ApplicationType applicationType,
      ServiceUserDetail user,
      boolean isRegulator,
      List<OverviewTab> applicationTabs
  ) {
    var furtherInformationRequestCards = furtherInformationRequestSummaryService
        .getSummaryCardsLatestFirst(applicationDetail, applicationType, user, isRegulator);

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
