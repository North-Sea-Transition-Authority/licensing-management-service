package uk.co.nstauthority.licensingmanagementservice.licence.application.caseevent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.IsMemberOfRegulatorTeam;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplicationInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = CaseEventFileController.class)
@Import(InvokingUserCanAccessApplicationInterceptorRule.class)
class CaseEventFileControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(3L).build();
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;

  @MockitoBean
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  @MockitoBean
  private CaseEventService caseEventService;

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().build();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(Map.of());
    when(applicationAccessService.userHasViewAccessToApplication(applicationDetail, Map.of(), USER.wuaId()))
        .thenReturn(true);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(CaseEventFileController.class).hasAnnotation(IsMemberOfRegulatorTeam.class);
    assertThat(CaseEventFileController.class.getAnnotation(InvokingUserCanAccessApplication.class).viewOnly())
        .isTrue();
  }

  @Test
  @SuppressWarnings("unchecked")
  void download_whenRegulator_thenDownloadsOnlyFilesOnTheApplicationsCaseEvents() throws Exception {
    var fileId = UUID.randomUUID();
    when(teamQueryService.userIsInRegulatorTeam(USER.wuaId())).thenReturn(true);
    when(fileControllerHelperService.downloadIf(eq(fileId), any(Predicate.class)))
        .thenReturn(ResponseEntity.ok(new InputStreamResource(new ByteArrayInputStream(new byte[0]))));

    mockMvc.perform(
            get(ReverseRouter.route(on(CaseEventFileController.class)
                .download(APPLICATION_TYPE, applicationDetail.getId(), fileId)))
                .with(user(USER))
        )
        .andExpect(status().isOk());

    var isAllowedCaptor = ArgumentCaptor.forClass(Predicate.class);
    verify(fileControllerHelperService).downloadIf(eq(fileId), isAllowedCaptor.capture());
    var fileOnApplication = ApplicationFileTestUtil.createUploadFile();
    var fileElsewhere = ApplicationFileTestUtil.createUploadFile();
    when(caseEventService.isFileOnApplicationEvent(fileOnApplication.getId(), applicationDetail.getApplication()))
        .thenReturn(true);
    when(caseEventService.isFileOnApplicationEvent(fileElsewhere.getId(), applicationDetail.getApplication()))
        .thenReturn(false);
    Predicate<UploadedFile> isAllowed = isAllowedCaptor.getValue();
    assertThat(isAllowed.test(fileOnApplication)).isTrue();
    assertThat(isAllowed.test(fileElsewhere)).isFalse();
  }

  @Test
  void download_whenNotRegulator_thenForbidden() throws Exception {
    var fileId = UUID.randomUUID();
    when(teamQueryService.userIsInRegulatorTeam(USER.wuaId())).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(CaseEventFileController.class)
                .download(APPLICATION_TYPE, applicationDetail.getId(), fileId)))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(fileControllerHelperService);
  }
}
