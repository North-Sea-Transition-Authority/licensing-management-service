package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;

@Service
public class FurtherInformationRequestSummaryService {

  private final FurtherInformationRequestRepository furtherInformationRequestRepository;
  private final ApplicationFileService applicationFileService;
  private final ApplicationAccessService applicationAccessService;

  FurtherInformationRequestSummaryService(
      FurtherInformationRequestRepository furtherInformationRequestRepository,
      ApplicationFileService applicationFileService,
      ApplicationAccessService applicationAccessService
  ) {
    this.furtherInformationRequestRepository = furtherInformationRequestRepository;
    this.applicationFileService = applicationFileService;
    this.applicationAccessService = applicationAccessService;
  }

  public List<SummaryCard> getSummaryCardsLatestFirst(
      ApplicationDetail applicationDetail,
      ApplicationType applicationType,
      ServiceUserDetail user,
      boolean isRegulator
  ) {
    var applicationId = applicationDetail.getApplication().getId();
    var canRespond = !isRegulator
        && applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, user.wuaId());
    var requests = furtherInformationRequestRepository.findByApplicationIdOrderByRequestedInstantDesc(applicationId);

    var respondedRequestIds = requests.stream()
        .filter(request -> request.getStatus() == FurtherInformationRequestStatus.RESPONDED)
        .map(request -> request.getId().toString())
        .toList();
    var filesByRequestId = respondedRequestIds.isEmpty()
        ? Map.<String, List<UploadedFile>>of()
        : applicationFileService.getUploadedFilesGroupedByUsageId(
            respondedRequestIds,
            FileUsageType.FURTHER_INFORMATION_RESPONSE_DOCUMENT.getUsageType()
        );

    return requests.stream()
        .map(request -> toSummaryCard(
            request,
            filesByRequestId.getOrDefault(request.getId().toString(), List.of()),
            applicationDetail,
            applicationType,
            canRespond
        ))
        .toList();
  }


  private static SummaryCard toSummaryCard(
      FurtherInformationRequest request,
      List<UploadedFile> responseFiles,
      ApplicationDetail applicationDetail,
      ApplicationType applicationType,
      boolean canRespond
  ) {
    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Status", request.getStatus().getDisplayName())
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(request.getRequestedInstant()))
        .addStringValue("Response deadline", DateFormatUtil.convertToDisplayText(request.getDeadlineDate()))
        .addStringValue("Reason for request", request.getRequestReason());

    if (request.getStatus() == FurtherInformationRequestStatus.RESPONDED) {
      summaryData
          .addStringValue("Response", request.getResponse())
          .addStringValue("Responded on", DateFormatUtil.convertToDisplayText(request.getResponseDate()));

      if (!responseFiles.isEmpty()) {
        summaryData.addFileValue(
            "Response files",
            responseFiles.stream()
                .map(file -> UploadedFileView.from(
                    file,
                    getFileDownloadUrl(file, request, applicationDetail, applicationType)
                ))
                .toList()
        );
      }
    }

    var card = SummaryCard.simpleSummaryCardWithHeading("Further information request", summaryData.build());

    return request.getStatus() == FurtherInformationRequestStatus.OPEN && canRespond
        ? card.withAction(new SummaryCardAction(
            "Respond",
            getRespondUrl(request, applicationDetail, applicationType)
        ))
        : card;
  }

  private static String getRespondUrl(
      FurtherInformationRequest request,
      ApplicationDetail applicationDetail,
      ApplicationType applicationType
  ) {
    return ReverseRouter.route(on(FurtherInformationResponseController.class)
        .render(applicationType, applicationDetail.getId(), request.getId()));
  }

  private static String getFileDownloadUrl(
      UploadedFile file,
      FurtherInformationRequest request,
      ApplicationDetail applicationDetail,
      ApplicationType applicationType
  ) {
    return ReverseRouter.route(on(FurtherInformationResponseFileController.class)
        .download(applicationType, applicationDetail.getId(), request.getId(), file.getId(), null));
  }
}
