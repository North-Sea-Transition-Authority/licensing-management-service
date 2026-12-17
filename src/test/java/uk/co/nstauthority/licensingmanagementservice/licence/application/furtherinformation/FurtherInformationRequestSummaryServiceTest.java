package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;

@ExtendWith(MockitoExtension.class)
class FurtherInformationRequestSummaryServiceTest {

  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(7L).build();
  private static final UUID OPEN_REQUEST_ID = UUID.randomUUID();
  private static final UUID RESPONDED_REQUEST_ID = UUID.randomUUID();
  private static final Instant NOW = Instant.parse("2024-03-01T10:15:30Z");
  private static final Instant EARLIER = NOW.minusSeconds(86400);
  private static final LocalDate DEADLINE = LocalDate.of(2024, Month.APRIL, 1);
  private static final String HEADING = "Further information request";

  @Mock
  private FurtherInformationRequestRepository repository;

  @Mock
  private ApplicationFileService applicationFileService;

  @Mock
  private ApplicationAccessService applicationAccessService;

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;

  @InjectMocks
  private FurtherInformationRequestSummaryService service;

  @BeforeEach
  void setUp() {
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder().withId(UUID.randomUUID()).build();
    applicationDetail.getScheduleWorkProgrammeApplication().setId(UUID.randomUUID());
  }

  @Test
  void getSummaryCardsLatestFirst_whenCanRespond_thenCardPerRequestInRepositoryOrderWithActionOnOpenOnly() {
    givenIndustryEditAccess(true);
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(applicationDetail.getApplication().getId()))
        .thenReturn(List.of(respondedRequest(), openRequest()));

    var result = service.getSummaryCardsLatestFirst(applicationDetail, APPLICATION_TYPE, USER, false);

    var expected = List.of(respondedCard(), openCard().withAction(new SummaryCardAction("Respond", respondUrl())));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void getSummaryCardsLatestFirst_whenRegulator_thenNoActionsAndAccessNotChecked() {
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(applicationDetail.getApplication().getId()))
        .thenReturn(List.of(openRequest()));

    var result = service.getSummaryCardsLatestFirst(applicationDetail, APPLICATION_TYPE, USER, true);

    assertThat(result).usingRecursiveComparison().isEqualTo(List.of(openCard()));
    verifyNoInteractions(applicationAccessService);
  }

  @Test
  void getSummaryCardsLatestFirst_whenViewOnlyIndustryUser_thenNoActions() {
    givenIndustryEditAccess(false);
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(applicationDetail.getApplication().getId()))
        .thenReturn(List.of(openRequest()));

    var result = service.getSummaryCardsLatestFirst(applicationDetail, APPLICATION_TYPE, USER, false);

    assertThat(result).usingRecursiveComparison().isEqualTo(List.of(openCard()));
  }

  @Test
  void getSummaryCardsLatestFirst_whenRespondedRequestHasFiles_thenCardListsFilesWithDownloadUrls() {
    var file = ApplicationFileTestUtil.createUploadFile();
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(applicationDetail.getApplication().getId()))
        .thenReturn(List.of(respondedRequest()));
    when(applicationFileService.getUploadedFilesGroupedByUsageId(
        List.of(RESPONDED_REQUEST_ID.toString()),
        FileUsageType.FURTHER_INFORMATION_RESPONSE_DOCUMENT.getUsageType()
    )).thenReturn(Map.of(RESPONDED_REQUEST_ID.toString(), List.of(file)));

    var result = service.getSummaryCardsLatestFirst(applicationDetail, APPLICATION_TYPE, USER, true);

    var downloadUrl = ReverseRouter.route(on(FurtherInformationResponseFileController.class)
        .download(APPLICATION_TYPE, applicationDetail.getId(), RESPONDED_REQUEST_ID, file.getId(), null));
    var expected = SummaryCard.simpleSummaryCardWithHeading(HEADING, SummaryDataView.newBuilder()
        .addStringValue("Status", "Responded")
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(NOW))
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", "More detail needed")
        .addStringValue("Response", "Here is the detail")
        .addStringValue("Responded on", "5 March 2024")
        .addFileValue("Response files", List.of(UploadedFileView.from(file, downloadUrl)))
        .build());
    assertThat(result).usingRecursiveComparison().isEqualTo(List.of(expected));
  }

  private static FurtherInformationRequest respondedRequest() {
    var request = new FurtherInformationRequest();
    request.setId(RESPONDED_REQUEST_ID);
    request.setStatus(FurtherInformationRequestStatus.RESPONDED);
    request.setRequestedInstant(NOW);
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason("More detail needed");
    request.setResponse("Here is the detail");
    request.setResponseDate(LocalDate.of(2024, Month.MARCH, 5));
    return request;
  }

  private static FurtherInformationRequest openRequest() {
    var request = new FurtherInformationRequest();
    request.setId(OPEN_REQUEST_ID);
    request.setStatus(FurtherInformationRequestStatus.OPEN);
    request.setRequestedInstant(EARLIER);
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason("Earlier reason");
    return request;
  }

  private static SummaryCard respondedCard() {
    return SummaryCard.simpleSummaryCardWithHeading(HEADING, SummaryDataView.newBuilder()
        .addStringValue("Status", "Responded")
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(NOW))
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", "More detail needed")
        .addStringValue("Response", "Here is the detail")
        .addStringValue("Responded on", "5 March 2024")
        .build());
  }

  private static SummaryCard openCard() {
    return SummaryCard.simpleSummaryCardWithHeading(HEADING, SummaryDataView.newBuilder()
        .addStringValue("Status", "Open")
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(EARLIER))
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", "Earlier reason")
        .build());
  }

  private void givenIndustryEditAccess(boolean hasAccess) {
    when(applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, USER.wuaId()))
        .thenReturn(hasAccess);
  }

  private String respondUrl() {
    return ReverseRouter.route(on(FurtherInformationResponseController.class)
        .render(APPLICATION_TYPE, applicationDetail.getId(), OPEN_REQUEST_ID));
  }
}
