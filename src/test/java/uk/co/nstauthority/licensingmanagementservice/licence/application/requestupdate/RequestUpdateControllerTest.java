package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateController.PAGE_TITLE;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBannerType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = RequestUpdateController.class)
class RequestUpdateControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(2L).build();
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.CONTINUATION_APPLICATION;
  private static final String OVERVIEW_URL = "/overview";

  @MockitoBean
  private RequestUpdateService requestUpdateService;

  @MockitoBean
  private RequestUpdateFormValidator requestUpdateFormValidator;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private LicenceContinuationApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    applicationDetail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setApplicationReference("LC/1");

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(handler.getOverviewUrl(applicationDetail, null)).thenReturn(OVERVIEW_URL);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(RequestUpdateController.class.getAnnotation(ApplicationActionEndPoint.class).value())
        .isEqualTo(CommonApplicationAction.REQUEST_UPDATE);
    assertThat(RequestUpdateController.class.getAnnotation(InvokingUserCanAccessApplication.class).viewOnly())
        .isFalse();
  }

  @Test
  void render_whenNoApplicationAccess_thenForbidden() throws Exception {
    givenUserHasApplicationAccess(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(RequestUpdateController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_whenNoActionAccess_thenForbidden() throws Exception {
    givenUserHasApplicationAccess(true);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.REQUEST_UPDATE)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(RequestUpdateController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_thenReturnsFormWithBackLinkToOverview() throws Exception {
    givenUserPassesAccessChecks();

    mockMvc.perform(
            get(ReverseRouter.route(on(RequestUpdateController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/requestUpdate"))
        .andExpect(model().attribute("pageTitle", PAGE_TITLE))
        .andExpect(model().attribute("caption", "LC/1"))
        .andExpect(model().attribute("requestTypes", UpdateRequestType.getOptions()))
        .andExpect(model().attribute("backUrl", OVERVIEW_URL))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void save_whenFormValid_thenRequestsUpdateAndRedirectsToOverview() throws Exception {
    givenUserPassesAccessChecks();
    when(requestUpdateFormValidator.isValid(any(RequestUpdateForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(RequestUpdateController.class)
                .save(APPLICATION_TYPE, applicationDetail.getId(), null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(OVERVIEW_URL));

    verify(requestUpdateService).requestUpdate(eq(handler), eq(applicationDetail), any(RequestUpdateForm.class), eq(USER));
  }

  @ParameterizedTest
  @CsvSource({
      "APPLICATION_UPDATE, Update requested on LC/1",
      "FURTHER_INFORMATION_REQUEST, FIR requested on LC/1"
  })
  void save_whenFormValid_thenSuccessBannerReflectsRequestType(UpdateRequestType requestType, String expectedHeading)
      throws Exception {
    givenUserPassesAccessChecks();
    when(requestUpdateFormValidator.isValid(any(RequestUpdateForm.class), any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(RequestUpdateController.class)
                .save(APPLICATION_TYPE, applicationDetail.getId(), null, null, null, null)))
                .param("requestType", requestType.name())
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attribute(
            "notificationBanner",
            new NotificationBanner("Success", expectedHeading, null, NotificationBannerType.SUCCESS)
        ));
  }

  @Test
  void save_whenFormInvalid_thenReturnsFormWithoutRequestingUpdate() throws Exception {
    givenUserPassesAccessChecks();
    when(requestUpdateFormValidator.isValid(any(RequestUpdateForm.class), any(Errors.class))).thenReturn(false);

    mockMvc.perform(
            post(ReverseRouter.route(on(RequestUpdateController.class)
                .save(APPLICATION_TYPE, applicationDetail.getId(), null, null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/requestUpdate"));

    verify(requestUpdateService, never()).requestUpdate(any(), any(), any(), any());
  }

  private void givenUserPassesAccessChecks() {
    givenUserHasApplicationAccess(true);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.REQUEST_UPDATE)).thenReturn(true);
  }

  private void givenUserHasApplicationAccess(boolean hasAccess) {
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(Map.of());
    when(applicationAccessService.userHasAccessToApplication(applicationDetail, Map.of(), USER.wuaId()))
        .thenReturn(hasAccess);
  }
}
