package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = CorrectRecordOfDecisionController.class)
class CorrectRecordOfDecisionControllerTest extends AbstractControllerTest {

  private static final Long REGULATOR_WUA_ID = 1L;
  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(REGULATOR_WUA_ID)
      .build();

  @MockitoBean
  private RecordOfDecisionTaskListService recordOfDecisionTaskListService;

  @Test
  void classAnnotations_presentAndCorrect() {
    assertThat(CorrectRecordOfDecisionController.class)
        .hasAnnotation(ScheduleAmendmentApplicationHasStatus.class)
        .hasAnnotation(InvokingUserCanAccessScheduleApplication.class)
        .hasAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class);
    assertThat(CorrectRecordOfDecisionController.class
        .getAnnotation(ScheduleAmendmentApplicationHasStatus.class).value())
        .containsOnly(ApplicationStatus.DSP_UPLOADED);
    assertThat(CorrectRecordOfDecisionController.class
        .getAnnotation(ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.ActionEndPoint.class).value())
        .containsOnly(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD);
  }

  @Test
  void correct_whenNoActionAccess_thenForbidden() throws Exception {
    var applicationDetail = buildApplicationDetail();
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD)))
        .thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(CorrectRecordOfDecisionController.class)
                .correct(applicationDetail.getId(), null, null)))
                .with(user(USER)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(recordOfDecisionTaskListService);
  }

  @Test
  void correct_whenAccessGranted_thenStartsDraftAndRedirectsToTaskList() throws Exception {
    var applicationDetail = buildApplicationDetail();
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasAccessToApplication(eq(applicationDetail), anyMap(), eq(REGULATOR_WUA_ID)))
        .thenReturn(true);
    when(scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(applicationDetail, USER, List.of(ScheduleWorkProgrammeApplicationActionItem.CORRECT_DECISION_RECORD)))
        .thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(CorrectRecordOfDecisionController.class)
                .correct(applicationDetail.getId(), null, null)))
                .with(user(USER)))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
            .getTaskList(applicationDetail.getId(), null, null))));

    verify(recordOfDecisionTaskListService).startDecision(applicationDetail, USER);
  }

  private ScheduleWorkProgrammeApplicationDetail buildApplicationDetail() {
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(ApplicationStatus.DSP_UPLOADED)
        .build();
  }
}
