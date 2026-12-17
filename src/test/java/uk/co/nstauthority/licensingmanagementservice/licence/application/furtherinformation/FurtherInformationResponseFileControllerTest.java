package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = FurtherInformationResponseFileController.class)
class FurtherInformationResponseFileControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(1L)
      .build();
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  private static final UUID REQUEST_ID = UUID.randomUUID();
  private static final UUID FILE_ID = UUID.randomUUID();

  @MockitoBean
  private FileControllerHelperService fileControllerHelperService;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setId(UUID.randomUUID());

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
  }

  @Test
  void download_whenNoViewAccess_thenForbidden() throws Exception {
    givenUserHasViewAccess(false);

    mockMvc.perform(get(downloadUrl()).with(user(USER)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(fileControllerHelperService);
  }

  @Test
  void download_whenRequestIsOnApplication_thenDownloadsFileUsingResponseUsage() throws Exception {
    givenUserHasViewAccess(true);
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, applicationDetail.getApplication().getId()))
        .thenReturn(Optional.of(requestOnApplication(applicationDetail.getApplication().getId())));
    when(fileControllerHelperService.download(eq(FILE_ID), any(), eq(USER)))
        .thenReturn(ResponseEntity.ok(mock(InputStreamResource.class)));

    mockMvc.perform(get(downloadUrl()).with(user(USER)))
        .andExpect(status().isOk());

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Supplier<ApplicationFileUsage>> usageCaptor = ArgumentCaptor.forClass(Supplier.class);
    verify(fileControllerHelperService).download(eq(FILE_ID), usageCaptor.capture(), eq(USER));
    assertThat(usageCaptor.getValue().get()).isEqualTo(FurtherInformationResponseFileUsage.fromRequestId(REQUEST_ID));
  }

  @Test
  void download_whenRequestIsNotOnApplication_thenNotFound() throws Exception {
    givenUserHasViewAccess(true);
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, applicationDetail.getApplication().getId()))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(downloadUrl()).with(user(USER)))
        .andExpect(status().isNotFound());

    verifyNoInteractions(fileControllerHelperService);
  }

  private String downloadUrl() {
    return ReverseRouter.route(on(FurtherInformationResponseFileController.class)
        .download(APPLICATION_TYPE, applicationDetail.getId(), REQUEST_ID, FILE_ID, null));
  }

  private static FurtherInformationRequest requestOnApplication(UUID applicationId) {
    var request = new FurtherInformationRequest();
    request.setId(REQUEST_ID);
    request.setApplicationId(applicationId);
    request.setStatus(FurtherInformationRequestStatus.RESPONDED);
    return request;
  }

  private void givenUserHasViewAccess(boolean hasAccess) {
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(Map.of());
    when(applicationAccessService.userHasViewAccessToApplication(applicationDetail, Map.of(), USER.wuaId()))
        .thenReturn(hasAccess);
  }

  @Test
  void delete_whenUserCanRespond_thenDeletesUnlinkedFile() throws Exception {
    givenUserHasViewAccess(true);
    givenUserCanRespond(true);
    when(fileControllerHelperService.deleteUnlinked(FILE_ID, USER))
        .thenReturn(ResponseEntity.ok(FileDeleteResponse.success(FILE_ID)));

    mockMvc.perform(post(deleteUrl()).with(user(USER)).with(csrf()))
        .andExpect(status().isOk());

    verify(fileControllerHelperService).deleteUnlinked(FILE_ID, USER);
  }

  @Test
  void delete_whenUserCannotRespond_thenForbidden() throws Exception {
    givenUserHasViewAccess(true);
    givenUserCanRespond(false);

    mockMvc.perform(post(deleteUrl()).with(user(USER)).with(csrf()))
        .andExpect(status().isForbidden());

    verifyNoInteractions(fileControllerHelperService);
  }

  private String deleteUrl() {
    return ReverseRouter.route(on(FurtherInformationResponseFileController.class)
        .delete(APPLICATION_TYPE, applicationDetail.getId(), REQUEST_ID, FILE_ID, null));
  }

  private void givenUserCanRespond(boolean canRespond) {
    var openRequest = requestOnApplication(applicationDetail.getApplication().getId());
    openRequest.setStatus(FurtherInformationRequestStatus.OPEN);
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, applicationDetail.getApplication().getId())).thenReturn(Optional.of(openRequest));
    when(applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, USER.wuaId()))
        .thenReturn(canRespond);
  }
}
