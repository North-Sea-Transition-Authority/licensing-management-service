package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.fivium.fileuploadlibrary.fds.UploadedFileForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumCorrectedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumUploadedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspCorrectedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspUploadedPayload;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.letter.ApplicationLetterService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.EnergyPortalUserTestUtil;

@ExtendWith(MockitoExtension.class)
class UploadDspServiceTest {

  @Mock
  private ScheduleWorkProgrammeApplicationDetailRepository detailRepository;

  @Mock
  private ApplicationFileService applicationFileService;

  @Mock
  private ApplicationLetterService applicationLetterService;

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private EnergyPortalUserService energyPortalUserService;

  @InjectMocks
  private UploadDspService service;

  @BeforeEach
  void setUp() {
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
  }

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  void getFormForApplication_whenDecisionDateSet_populatesDate() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    applicationDetail.setDecisionDate(LocalDate.of(2024, Month.MARCH, 15));

    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.fromApplication(application)))
        .thenReturn(List.of());

    var form = service.getFormForApplication(applicationDetail);

    assertThat(form.getDecisionDate().getAsLocalDate()).isEqualTo(Optional.of(LocalDate.of(2024, Month.MARCH, 15)));
  }

  @Test
  void getFormForApplication_whenDecisionDateNull_leavesDateBlank() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();

    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.fromApplication(application)))
        .thenReturn(List.of());

    var form = service.getFormForApplication(applicationDetail);

    assertThat(form.getDecisionDate().getAsLocalDate()).isEmpty();
  }

  @Test
  void getFormForApplication_returnsFilesFromApplicationFileService() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();

    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.fromApplication(application)))
        .thenReturn(List.of());

    var form = service.getFormForApplication(applicationDetail);

    assertThat(form.getFinalDecisionSupportPapers()).isEmpty();
  }

  @Test
  void uploadDspDateStatusAndSaves() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var form = new UploadDspForm();
    form.getDecisionDate().setDate(LocalDate.of(2024, Month.MARCH, 15));

    service.uploadDsp(applicationDetail, form);

    assertThat(applicationDetail.getDecisionDate()).isEqualTo(LocalDate.of(2024, Month.MARCH, 15));
    assertThat(applicationDetail.getStatus()).isEqualTo(ApplicationStatus.DSP_UPLOADED);
    verify(applicationLetterService).createDocumentInstance(application);
    verify(detailRepository).save(applicationDetail);
  }

  @Test
  void uploadDsp_savesDocuments() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var form = new UploadDspForm();
    form.getDecisionDate().setDate(LocalDate.of(2024, Month.MARCH, 15));
    var papers = new ArrayList<UploadedFileForm>(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("decision.pdf", "Final decision paper")));
    form.setFinalDecisionSupportPapers(papers);

    service.uploadDsp(applicationDetail, form);

    verify(applicationFileService).saveDocuments(
        UploadDspFileUsage.fromApplication(application),
        papers
    );
  }

  @Test
  void uploadDsp_recordsCaseEventWithUploadedFiles() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var form = new UploadDspForm();
    form.getDecisionDate().setDate(LocalDate.of(2024, Month.MARCH, 15));
    form.setFinalDecisionSupportPapers(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("decision.pdf", "Final decision paper")));

    service.uploadDsp(applicationDetail, form);

    verify(caseEventService).recordCaseEvent(
        CaseEventType.DSP_UPLOADED,
        application,
        new DspUploadedPayload(List.of(FileUploadTestUtil.FILE_ID))
    );
  }

  @Test
  void correctDsp_replacesFilesAndRecordsCaseEvent() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var form = new UploadDspForm();
    var papers = new ArrayList<UploadedFileForm>(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("corrected.pdf", "Corrected paper")));
    form.setFinalDecisionSupportPapers(papers);
    var fileUsage = UploadDspFileUsage.fromApplication(application);
    var supersededFileUsage = UploadDspFileUsage.supersededFromApplication(application);
    var replacedFile = ApplicationFileTestUtil.createUploadFile();
    when(applicationFileService.moveFiles(fileUsage, supersededFileUsage)).thenReturn(List.of(replacedFile));

    service.correctDsp(application, form);

    var inOrder = inOrder(applicationFileService, caseEventService);
    inOrder.verify(applicationFileService).moveFiles(fileUsage, supersededFileUsage);
    inOrder.verify(applicationFileService).saveDocuments(fileUsage, papers);
    inOrder.verify(caseEventService).recordCaseEvent(
        CaseEventType.DSP_CORRECTED,
        application,
        new DspCorrectedPayload(List.of(replacedFile.getId()), List.of(FileUploadTestUtil.FILE_ID))
    );
    assertThat(applicationDetail.getStatus()).isEqualTo(ApplicationStatus.DSP_UPLOADED);
    verifyNoMoreInteractions(detailRepository, applicationLetterService);
  }

  @Test
  void correctAddendum_movesEveryFileOfTheReplacedAddendumAndRecordsCaseEvent() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var replacedFile = addendumFile("2026-01-01T10:00:00Z");
    var otherReplacedFile = addendumFile("2026-01-01T10:00:01Z");
    var replaced = new DspAddendum(List.of(replacedFile, otherReplacedFile));
    var corrected = new ArrayList<UploadedFileForm>(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("corrected.pdf", "Corrected addendum")));

    service.correctAddendum(application, replaced, corrected);

    var inOrder = inOrder(applicationFileService, caseEventService);
    var supersededUsage = UploadDspFileUsage.supersededAddendumFromApplication(application);
    inOrder.verify(applicationFileService).moveFile(replacedFile, supersededUsage);
    inOrder.verify(applicationFileService).moveFile(otherReplacedFile, supersededUsage);
    inOrder.verify(applicationFileService)
        .saveDocuments(UploadDspFileUsage.addendumFromApplication(application), corrected);
    inOrder.verify(caseEventService).recordCaseEvent(
        CaseEventType.DSP_ADDENDUM_CORRECTED,
        application,
        new DspAddendumCorrectedPayload(
            List.of(replacedFile.getId(), otherReplacedFile.getId()), List.of(FileUploadTestUtil.FILE_ID))
    );
    assertThat(applicationDetail.getStatus()).isEqualTo(ApplicationStatus.DSP_UPLOADED);
  }

  @Test
  void getAddendums_groupsFilesByUploadInTheOrderOfTheCaseEvents() {
    var application = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build()
        .getScheduleWorkProgrammeApplication();
    var first = addendumFile("2026-01-01T10:00:00Z");
    var firstSibling = addendumFile("2026-01-01T10:00:01Z");
    var correctedSecond = addendumFile("2026-02-01T10:00:00Z");
    var third = addendumFile("2026-01-03T10:00:00Z");
    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.addendumFromApplication(application)))
        .thenReturn(List.of(third, correctedSecond, first, firstSibling));
    when(caseEventService.getAddendumFileIdGroups(application)).thenReturn(List.of(
        List.of(first.getId(), firstSibling.getId()),
        List.of(correctedSecond.getId()),
        List.of(third.getId())));

    var result = service.getAddendums(application);

    assertThat(result).containsExactly(
        new DspAddendum(List.of(first, firstSibling)),
        new DspAddendum(List.of(correctedSecond)),
        new DspAddendum(List.of(third)));
  }

  private static UploadedFile addendumFile(String uploadedAt) {
    var file = ApplicationFileTestUtil.createUploadFile();
    file.setUploadedAt(Instant.parse(uploadedAt));
    return file;
  }

  @Test
  void addAddendum_filesAddendumsAndRecordsCaseEvent() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    var form = new UploadDspForm();
    var addendums = new ArrayList<UploadedFileForm>(List.of(
        FileUploadTestUtil.getUploadedFileFormWithDescription("addendum.pdf", "Addendum")));
    form.setDspAddendums(addendums);

    service.addAddendum(application, form);

    var inOrder = inOrder(applicationFileService, caseEventService);
    inOrder.verify(applicationFileService)
        .saveDocuments(UploadDspFileUsage.addendumFromApplication(application), addendums);
    inOrder.verify(caseEventService).recordCaseEvent(
        CaseEventType.DSP_ADDENDUM_UPLOADED,
        application,
        new DspAddendumUploadedPayload(List.of(FileUploadTestUtil.FILE_ID))
    );
    assertThat(applicationDetail.getStatus()).isEqualTo(ApplicationStatus.DSP_UPLOADED);
    verifyNoMoreInteractions(detailRepository, applicationLetterService);
  }

  @Test
  void getCurrentDsp_returnsDecisionDateFilesAndUploader() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    applicationDetail.setDecisionDate(LocalDate.of(2024, Month.MARCH, 15));
    var fileId = UUID.randomUUID();
    var uploadedAt = Instant.parse("2024-03-16T10:15:00Z");
    var file = mock(UploadedFile.class);
    when(file.getId()).thenReturn(fileId);
    when(file.getName()).thenReturn("decision.pdf");
    when(file.getDescription()).thenReturn("Final decision paper");
    when(file.getUploadedBy()).thenReturn("5");
    when(file.getUploadedAt()).thenReturn(uploadedAt);
    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.fromApplication(application)))
        .thenReturn(List.of(file));
    var addendumId = UUID.randomUUID();
    var addendum = mock(UploadedFile.class);
    when(caseEventService.getAddendumFileIdGroups(application)).thenReturn(List.of(List.of(addendumId)));
    when(addendum.getId()).thenReturn(addendumId);
    when(addendum.getName()).thenReturn("addendum.pdf");
    when(addendum.getDescription()).thenReturn("Addendum");
    when(addendum.getUploadedBy()).thenReturn("5");
    when(addendum.getUploadedAt()).thenReturn(uploadedAt);
    when(applicationFileService.getUploadedFiles(UploadDspFileUsage.addendumFromApplication(application)))
        .thenReturn(List.of(addendum));
    var uploader = EnergyPortalUserJson.from(EnergyPortalUserTestUtil.newBuilder()
        .withWebUserAccountId(5L)
        .withForename("Jane")
        .withSurname("Smith")
        .build());
    when(energyPortalUserService.getEnergyPortalUserMap(
        Set.of(WebUserAccountId.from(5L)), UploadDspService.UPLOADER_USER_PURPOSE))
        .thenReturn(Map.of(WebUserAccountId.from(5L), uploader));

    var result = service.getCurrentDsp(applicationDetail);

    var expected = new CurrentDspView(
        DateFormatUtil.convertToDisplayText(LocalDate.of(2024, Month.MARCH, 15)),
        List.of(new CurrentDspView.DspFileView(
            "decision.pdf",
            ReverseRouter.route(on(UploadDspController.class)
                .downloadFile(fileId, applicationDetail.getId(), null, null)),
            "Final decision paper"
        )),
        List.of(new CurrentDspView.DspAddendumView(
            addendumId,
            List.of(new CurrentDspView.DspFileView(
                "addendum.pdf",
                ReverseRouter.route(on(UploadDspController.class)
                    .downloadAddendum(addendumId, applicationDetail.getId(), null, null)),
                "Addendum")),
            uploader.displayName(),
            DateFormatUtil.convertToDisplayTextWithTime(uploadedAt)
        )),
        "%s, %s".formatted(uploader.displayName(), DateFormatUtil.convertToDisplayTextWithTime(uploadedAt))
    );
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }
}
