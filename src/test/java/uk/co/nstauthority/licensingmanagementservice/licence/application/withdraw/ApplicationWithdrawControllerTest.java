package uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.ApplicationActionEndPoint;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.workarea.WorkAreaController;

@ContextConfiguration(classes = ApplicationWithdrawController.class)
class ApplicationWithdrawControllerTest extends AbstractControllerTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(1L)
      .build();
  private static final ApplicationType APPLICATION_TYPE = ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  private static final String OVERVIEW_URL = "/overview";
  private static final String WITHDRAWAL_REASON = "The licensee no longer needs the extension";

  @MockitoBean
  private ApplicationWithdrawService applicationWithdrawService;

  @MockitoBean
  private ApplicationWithdrawReasonValidator applicationWithdrawReasonValidator;

  private final ApplicationTypeHandler handler = mock(ApplicationTypeHandler.class);

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;

  @BeforeEach
  void setUp() {
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    applicationDetail.getApplication().setApplicationReference("CS1/2026/1");

    when(applicationTypeHandlerRegistry.getHandler(APPLICATION_TYPE)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
  }

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(ApplicationWithdrawController.class.getAnnotation(ApplicationActionEndPoint.class).value())
        .isEqualTo(CommonApplicationAction.WITHDRAW);
    assertThat(ApplicationWithdrawController.class.getAnnotation(InvokingUserCanAccessApplication.class).viewOnly())
        .isFalse();
  }

  @Test
  void render_whenNoActionAccess_thenForbidden() throws Exception {
    givenUserHasApplicationAccess();
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.WITHDRAW)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationWithdrawController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void render_thenReturnsFormWithCancelLinkToOverview() throws Exception {
    givenUserPassesAccessChecks();
    givenPageCaption();

    mockMvc.perform(
            get(ReverseRouter.route(on(ApplicationWithdrawController.class).render(APPLICATION_TYPE, applicationDetail.getId())))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/withdrawApplication"))
        .andExpect(model().attribute("pageCaption", "Carbon storage - CS1 - CS1/2026/1"))
        .andExpect(model().attribute("cancelUrl", OVERVIEW_URL))
        .andExpect(model().attributeExists("form"));
  }

  @Test
  void withdraw_whenReasonGiven_thenWithdrawsAndRedirectsToWorkAreaWithBanner() throws Exception {
    givenUserPassesAccessChecks();
    when(applicationWithdrawReasonValidator.isValid(any(Errors.class))).thenReturn(true);

    mockMvc.perform(
            post(ReverseRouter.route(on(ApplicationWithdrawController.class)
                .withdraw(APPLICATION_TYPE, applicationDetail.getId(), null, null, null)))
                .param("reasonForWithdrawal", WITHDRAWAL_REASON)
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(WorkAreaController.class).getWorkArea(null, null))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("%s CS1/2026/1 for licence %s has been withdrawn".formatted(
                APPLICATION_TYPE.getDisplayName(),
                applicationDetail.getLicence().getLicenceReference()
            ))
            .build()));

    verify(applicationWithdrawService).withdraw(handler, applicationDetail, WITHDRAWAL_REASON);
  }

  @Test
  void withdraw_whenNoReason_thenReturnsFormWithoutWithdrawing() throws Exception {
    givenUserPassesAccessChecks();
    givenPageCaption();
    when(applicationWithdrawReasonValidator.isValid(any(Errors.class))).thenReturn(false);

    mockMvc.perform(
            post(ReverseRouter.route(on(ApplicationWithdrawController.class)
                .withdraw(APPLICATION_TYPE, applicationDetail.getId(), null, null, null)))
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(view().name("lms/licence/application/withdrawApplication"));

    verifyNoInteractions(applicationWithdrawService);
  }

  private void givenPageCaption() {
    when(licenceService.getApplicationPageCaption(applicationDetail.getLicence(), "CS1/2026/1"))
        .thenReturn("Carbon storage - CS1 - CS1/2026/1");
    when(handler.getOverviewUrl(applicationDetail, null)).thenReturn(OVERVIEW_URL);
  }

  private void givenUserPassesAccessChecks() {
    givenUserHasApplicationAccess();
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.WITHDRAW)).thenReturn(true);
  }

  private void givenUserHasApplicationAccess() {
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(Map.of());
    when(applicationAccessService.userHasAccessToApplication(applicationDetail, Map.of(), USER.wuaId()))
        .thenReturn(true);
  }
}
