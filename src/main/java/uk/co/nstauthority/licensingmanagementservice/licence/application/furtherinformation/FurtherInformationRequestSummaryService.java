package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@Service
public class FurtherInformationRequestSummaryService {

  private final FurtherInformationRequestRepository furtherInformationRequestRepository;

  FurtherInformationRequestSummaryService(FurtherInformationRequestRepository furtherInformationRequestRepository) {
    this.furtherInformationRequestRepository = furtherInformationRequestRepository;
  }

  public List<SummaryCard> getSummaryCardsLatestFirst(UUID applicationId, boolean canRespond) {
    return furtherInformationRequestRepository.findByApplicationIdOrderByRequestedInstantDesc(applicationId).stream()
        .map(request -> toSummaryCard(request, canRespond))
        .toList();
  }

  private static SummaryCard toSummaryCard(FurtherInformationRequest request, boolean canRespond) {
    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Status", request.getStatus().getDisplayName())
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(request.getRequestedInstant()))
        .addStringValue("Response deadline", DateFormatUtil.convertToDisplayText(request.getDeadlineDate()))
        .addStringValue("Reason for request", request.getRequestReason());

    if (request.getStatus() == FurtherInformationRequestStatus.RESPONDED) {
      summaryData
          .addStringValue("Response", request.getResponse())
          .addStringValue("Responded on", DateFormatUtil.convertToDisplayText(request.getResponseDate()));
    }

    var card = SummaryCard.simpleSummaryCardWithHeading("Further information request", summaryData.build());

    return canRespond && request.getStatus() == FurtherInformationRequestStatus.OPEN
        ? card.withAction(new SummaryCardAction("Respond", "#"))
        : card;
  }
}
