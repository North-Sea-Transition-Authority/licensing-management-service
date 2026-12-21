package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.samePropertyValuesAs;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatus;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventView;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetailQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseevent.CaseEventFileController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.DecisionStringToTabConverter;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTabService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestSummaryService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersions;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.reviewandsubmit.LicenceScheduleSummarySectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffMode;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummarySectionDiff;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;

@ContextConfiguration(classes = {
    ScheduleWorkProgrammeApplicationOverviewController.class,
    DecisionStringToTabConverter.class,
    DiffMode.StringToEnumConverter.class,
    DiffMode.EnumToStringConverter.class,
    OverviewTabService.class
})
class ScheduleWorkProgrammeApplicationOverviewControllerTest extends AbstractControllerTest {

  private static final Long ORGANISATION_USER_WUA_ID = 2L;

  private static final String DRAFT_BANNER_TEXT = "This is a draft application.";
  private static final String INCOMPLETE_SECTIONS_BANNER_TEXT = "some sections are incomplete";
  private static final String MISSING_INFORMATION_BANNER_TITLE = "Missing information";
  private static final String SUBMISSION_BLOCKED_TEXT = "You will not be allowed to submit";

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder()
      .withWuaId(ORGANISATION_USER_WUA_ID)
      .build();

  @MockitoBean
  private ScheduleWorkProgrammeApplicationOverviewService overviewService;

  @MockitoBean
  private ApplicationDetailQueryService applicationDetailQueryService;

  @MockitoBean
  private LicenceScheduleSummarySectionService licenceScheduleSummarySectionService;

  @MockitoBean
  private RegulatorRoleService regulatorRoleService;

  @MockitoBean
  private CaseEventService caseEventService;

  @MockitoBean
  private FurtherInformationRequestSummaryService furtherInformationRequestSummaryService;

  @MockitoBean
  private ScheduleWorkProgrammeApplicationTaskListService taskListService;

  @MockitoBean
  private ScheduleWorkProgrammeApplicationSummaryDiffService summaryDiffService;

  @Test
  void renderOverview_classAnnotations_presentAndCorrect() {
    assertThat(ScheduleWorkProgrammeApplicationOverviewController.class)
        .hasAnnotation(ScheduleAmendmentApplicationHasStatus.class);
    assertThat(ScheduleWorkProgrammeApplicationOverviewController.class
        .getAnnotation(ScheduleAmendmentApplicationHasStatus.class).value())
        .containsExactlyInAnyOrder(
            ApplicationStatus.DRAFT,
            ApplicationStatus.SUBMITTED,
            ApplicationStatus.DSP_UPLOADED,
            ApplicationStatus.DRAFT_DECISION,
            ApplicationStatus.ISSUE_DECISION,
            ApplicationStatus.WITHDRAWN);
    assertThat(ScheduleWorkProgrammeApplicationOverviewController.class)
        .hasAnnotation(InvokingUserCanAccessScheduleApplication.class);
    assertThat(ScheduleWorkProgrammeApplicationOverviewController.class
        .getAnnotation(InvokingUserCanAccessScheduleApplication.class).viewOnly())
        .isTrue();
  }

  @Test
  void renderOverview_whenSubmitted_displaysApplicationContext() throws Exception {
    var licence = createLicence();
    var applicationDetailId = UUID.randomUUID();
    var submittedDatetime = Instant.parse("2024-03-15T10:30:00Z");
    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(licence);
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(licenceSchedule);
    var swpApp = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplication(licenceScheduleDetail);
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(applicationDetailId)
        .withStatus(ApplicationStatus.SUBMITTED)
        .withSubmittedDatetime(submittedDatetime)
        .withApplicationReference("LMS/EAA/2024/1")
        .withScheduleWorkProgrammeApplication(swpApp)
        .build();
    when(applicationDetailQueryService.getVersions(applicationDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(Map.of(), Optional.empty()));

    var applicationContext = new ScheduleWorkProgrammeApplicationContext(
        "LMS/EAA/2024/1",
        "Carbon storage licence - CS1",
        List.of(SummaryDataView.newBuilder()
            .addStringValue("Status", "Submitted")
            .addStringValue("Licence reference", "CS1")
            .addStringValue("Submitted by", "John Smith")
            .addStringValue("Submission date", "15 March 2024")
            .build())
    );

    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasViewAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(ORGANISATION_USER_WUA_ID)))
        .thenReturn(true);
    when(overviewService.getApplicationContext(applicationDetail, licence))
        .thenReturn(applicationContext);
    when(licenceScheduleSummarySectionService.getSummarySections(applicationDetail, USER))
        .thenReturn(List.of());
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of());

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetailId, null, null, null, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(view().name(
            "lms/licence/scheduleWorkProgrammeApplication/scheduleWorkProgrammeApplicationOverview"))
        .andExpect(model().attribute("applicationContext", applicationContext))
        .andExpect(model().attribute("summarySections", List.of()))
        .andExpect(model().attribute("accordionId", applicationDetailId))
        .andExpect(model().attribute("applicationActions", List.of()))
        .andExpect(model().attribute("availableTabs", List.of(OverviewTab.OVERVIEW)))
        .andExpect(model().attribute("selectedTab", OverviewTab.OVERVIEW))
        .andExpect(model().attribute("isDraft", false))
        .andExpect(model().attribute("hasIncompleteSections", false));

    verifyNoInteractions(taskListService);
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void renderOverview_whenDraft_thenIncompleteSectionsFlagReflectsSubmittability(boolean isSubmittable) throws Exception {
    var applicationDetail = createApplicationDetail(ApplicationStatus.DRAFT);
    stubOverviewFor(applicationDetail, USER);
    when(taskListService.isSubmittable(applicationDetail, USER)).thenReturn(isSubmittable);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, null, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("isDraft", true))
        .andExpect(model().attribute("hasIncompleteSections", !isSubmittable))
        .andExpect(content().string(containsString(DRAFT_BANNER_TEXT)))
        .andExpect(content().string(isSubmittable
            ? not(containsString(INCOMPLETE_SECTIONS_BANNER_TEXT))
            : containsString(INCOMPLETE_SECTIONS_BANNER_TEXT)))
        .andExpect(content().string(not(containsString(MISSING_INFORMATION_BANNER_TITLE))))
        .andExpect(content().string(not(containsString(SUBMISSION_BLOCKED_TEXT))));
  }

  @Test
  void renderOverview_whenRegulator_thenCaseEventsTabIsAvailable() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, regulatorUser);
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, null, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("availableTabs", List.of(OverviewTab.OVERVIEW, OverviewTab.CASE_EVENTS)))
        .andExpect(model().attribute("selectedTab", OverviewTab.OVERVIEW))
        .andExpect(model().attributeDoesNotExist("caseEventsSummaryItem"));

    verifyNoInteractions(caseEventService);
  }

  @Test
  void renderOverview_whenApplicationHasFurtherInformationRequests_thenFirTabShowsCardsInServiceOrder() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, regulatorUser);
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);
    var firCards = List.of(
        SummaryCard.simpleSummaryCardWithHeading("Further information request", SummaryDataView.newStringKeyValue("Status", "Open")),
        SummaryCard.simpleSummaryCardWithHeading("Further information request", SummaryDataView.newStringKeyValue("Status", "Responded"))
    );
    when(furtherInformationRequestSummaryService.getSummaryCardsLatestFirst(
        applicationDetail, ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, regulatorUser, true))
        .thenReturn(firCards);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.FURTHER_INFORMATION_REQUESTS, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("availableTabs", List.of(OverviewTab.OVERVIEW, OverviewTab.FURTHER_INFORMATION_REQUESTS, OverviewTab.CASE_EVENTS)))
        .andExpect(model().attribute("selectedTab", OverviewTab.FURTHER_INFORMATION_REQUESTS))
        .andExpect(model().attribute("furtherInformationRequestsSummaryItem", new SummaryItem("FIR", firCards)));
  }

  @Test
  void renderOverview_whenNoFurtherInformationRequestsAndFirTabSelected_thenForbidden() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, regulatorUser);
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.FURTHER_INFORMATION_REQUESTS, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());
  }

  @Test
  void renderOverview_whenRegulatorSelectsCaseEventsTab_thenCaseEventCardsAreShown() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, regulatorUser);
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    var caseEventView = new CaseEventView(
        CaseEventType.APPLICATION_SUBMITTED,
        Map.of(),
        "John Smith",
        Instant.parse("2026-09-24T10:15:30Z")
    );
    when(caseEventService.getCaseEventViews(
        eq(applicationDetail.getScheduleWorkProgrammeApplication()), any(Function.class)))
        .thenReturn(List.of(caseEventView));

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.CASE_EVENTS, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("selectedTab", OverviewTab.CASE_EVENTS))
        .andExpect(model().attribute(
            "caseEventsSummaryItem",
            new SummaryItem("Case events", List.of(caseEventView.toSummaryCard()))
        ));

    var downloadUrlCaptor = ArgumentCaptor.forClass(Function.class);
    verify(caseEventService).getCaseEventViews(eq(applicationDetail.getScheduleWorkProgrammeApplication()), downloadUrlCaptor.capture());
    var fileId = UUID.randomUUID();
    assertThat(downloadUrlCaptor.getValue().apply(fileId)).isEqualTo(ReverseRouter.route(on(CaseEventFileController.class)
        .download(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId(), fileId)));
  }

  @Test
  void renderOverview_whenNonRegulatorSelectsCaseEventsTab_thenForbidden() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasViewAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(ORGANISATION_USER_WUA_ID)))
        .thenReturn(true);
    when(regulatorRoleService.isRegulator(USER)).thenReturn(false);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.CASE_EVENTS, null)))
                .with(user(USER))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(caseEventService);
  }

  @Test
  void renderOverview_whenRegulatorSelectsLetterTab_thenForbidden() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasViewAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(regulatorUser.wuaId())))
        .thenReturn(true);
    when(regulatorRoleService.isRegulator(regulatorUser)).thenReturn(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.LETTER, null)))
                .with(user(regulatorUser))
        )
        .andExpect(status().isForbidden());

    verifyNoInteractions(caseEventService);
  }

  private ScheduleWorkProgrammeApplicationDetail createSubmittedApplicationDetail() {
    return createApplicationDetail(ApplicationStatus.SUBMITTED);
  }

  private ScheduleWorkProgrammeApplicationDetail createApplicationDetail(ApplicationStatus status) {
    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(createLicence());
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(licenceSchedule);
    var swpApp = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplication(licenceScheduleDetail);
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStatus(status)
        .withScheduleWorkProgrammeApplication(swpApp)
        .build();
  }

  @Test
  void renderOverview_exposesVersionOptionsAndFormForCurrentVersion() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, USER);
    var versionOptions = new LinkedHashMap<String, String>();
    versionOptions.put(applicationDetail.getId().toString(), "Version 1 - 15 March 2024 10:30");
    when(applicationDetailQueryService.getVersions(applicationDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(versionOptions, Optional.empty()));

    var expectedForm = new ApplicationVersionForm();
    expectedForm.setApplicationDetailId(applicationDetail.getId().toString());

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, null, null)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("versionOptions", versionOptions))
        .andExpect(model().attribute("versionForm", samePropertyValuesAs(expectedForm)))
        .andExpect(model().attribute("viewVersionUrl", ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .viewVersion(applicationDetail.getId(), null, null))));
  }

  @Test
  void viewVersion_whenVersionIsOffered_thenRedirectsToThatVersionsOverview() throws Exception {
    var currentDetail = createSubmittedApplicationDetail();
    var previousVersionId = UUID.randomUUID();
    stubOverviewFor(currentDetail, USER);
    when(applicationDetailQueryService.getVersions(currentDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(Map.of(
        currentDetail.getId().toString(), "Version 2",
        previousVersionId.toString(), "Version 1"
    ), Optional.empty()));

    mockMvc.perform(
            post(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .viewVersion(currentDetail.getId(), null, null)))
                .param("applicationDetailId", previousVersionId.toString())
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(previousVersionId, null, null, null, null)) + "?diffMode=no-diffing"));
  }

  @Test
  void viewVersion_whenCompareWithPreviousSelected_thenRedirectsWithDiffMode() throws Exception {
    var currentDetail = createSubmittedApplicationDetail();
    stubOverviewFor(currentDetail, USER);
    when(applicationDetailQueryService.getVersions(currentDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(Map.of(currentDetail.getId().toString(), "Version 2"), Optional.empty()));

    mockMvc.perform(
            post(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .viewVersion(currentDetail.getId(), null, null)))
                .param("applicationDetailId", currentDetail.getId().toString())
                .param("compareWithPrevious", "true")
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(currentDetail.getId(), null, null, null, null)) + "?diffMode=diff-with-previous"));
  }

  @Test
  void renderOverview_whenDiffModeRequestedAndPreviousVersionExists_thenShowsDiffInsteadOfSummary() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, USER);
    var versionOptions = Map.of(applicationDetail.getId().toString(), "Version 2");
    var versions = new ApplicationVersions(versionOptions, Optional.of(createSubmittedApplicationDetail()));
    when(applicationDetailQueryService.getVersions(applicationDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(versions);
    var sectionDiffs = List.<SummarySectionDiff>of();
    when(summaryDiffService.diffWithPrevious(applicationDetail, versions, DiffMode.DIFF_WITH_PREVIOUS, USER)).thenReturn(Optional.of(sectionDiffs));

    var expectedForm = new ApplicationVersionForm();
    expectedForm.setApplicationDetailId(applicationDetail.getId().toString());
    expectedForm.setCompareWithPrevious(true);

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.OVERVIEW, DiffMode.DIFF_WITH_PREVIOUS)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("summarySectionDiffs", sectionDiffs))
        .andExpect(model().attributeDoesNotExist("summarySections"))
        .andExpect(model().attribute("canDiffWithPrevious", true))
        .andExpect(model().attribute("versionForm", samePropertyValuesAs(expectedForm)));
  }

  @Test
  void renderOverview_whenDiffModeRequestedAndNoPreviousVersion_thenFallsBackToSummary() throws Exception {
    var applicationDetail = createSubmittedApplicationDetail();
    stubOverviewFor(applicationDetail, USER);
    when(summaryDiffService.diffWithPrevious(applicationDetail, new ApplicationVersions(Map.of(), Optional.empty()), DiffMode.DIFF_WITH_PREVIOUS, USER)).thenReturn(Optional.empty());

    mockMvc.perform(
            get(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(applicationDetail.getId(), null, null, OverviewTab.OVERVIEW, DiffMode.DIFF_WITH_PREVIOUS)))
                .with(user(USER))
        )
        .andExpect(status().isOk())
        .andExpect(model().attribute("summarySections", List.of()))
        .andExpect(model().attributeDoesNotExist("summarySectionDiffs"))
        .andExpect(model().attribute("canDiffWithPrevious", false));
  }

  @Test
  void viewVersion_whenVersionIsNotOffered_thenBadRequest() throws Exception {
    var currentDetail = createSubmittedApplicationDetail();
    stubOverviewFor(currentDetail, USER);
    when(applicationDetailQueryService.getVersions(currentDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(Map.of(currentDetail.getId().toString(), "Version 1"), Optional.empty()));

    mockMvc.perform(
            post(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .viewVersion(currentDetail.getId(), null, null)))
                .param("applicationDetailId", UUID.randomUUID().toString())
                .with(user(USER))
                .with(csrf())
        )
        .andExpect(status().isBadRequest());
  }

  private void stubOverviewFor(ScheduleWorkProgrammeApplicationDetail applicationDetail, ServiceUserDetail user) {
    when(applicationDetailQueryService.getVersions(applicationDetail, ScheduleWorkProgrammeApplicationOverviewService.VIEWABLE_STATUSES))
        .thenReturn(new ApplicationVersions(Map.of(), Optional.empty()));
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(applicationAccessService.userHasViewAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        eq(user.wuaId())))
        .thenReturn(true);
    when(overviewService.getApplicationContext(applicationDetail, applicationDetail.getLicence()))
        .thenReturn(new ScheduleWorkProgrammeApplicationContext("LMS/EAA/2024/1", "Carbon storage licence - CS1", List.of()));
    when(licenceScheduleSummarySectionService.getSummarySections(applicationDetail, user))
        .thenReturn(List.of());
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, user))
        .thenReturn(List.of());
  }

  private Licence createLicence() {
    var licence = new Licence();
    licence.setId(1);
    licence.setType(LicenceType.CARBON_STORAGE);
    licence.setLicenceReference("CS1");
    return licence;
  }
}
