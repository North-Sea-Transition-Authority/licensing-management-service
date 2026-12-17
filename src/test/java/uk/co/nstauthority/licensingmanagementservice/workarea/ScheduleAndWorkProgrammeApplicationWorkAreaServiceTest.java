package uk.co.nstauthority.licensingmanagementservice.workarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.OrganisationUnit;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.tasklist.ScheduleWorkProgrammeApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryKeyValue;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaItemView;

@ExtendWith(MockitoExtension.class)
class ScheduleAndWorkProgrammeApplicationWorkAreaServiceTest {

  @Mock
  private ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  @Mock
  private ApplicationAccessService applicationAccessService;

  @Mock
  private RegulatorRoleService regulatorRoleService;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private ApplicationWorkAreaService applicationWorkAreaService;

  @Mock
  private EnergyPortalUserService energyPortalUserService;

  @InjectMocks
  private ScheduleAndWorkProgrammeApplicationWorkAreaService scheduleAndWorkProgrammeApplicationWorkAreaService;

  private Licence licence1, licence2;
  private ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2;
  private ServiceUserDetail serviceUserDetail;
  private Instant testInstant;

  private final WorkAreaContextTestUtil.Builder contextBuilder = WorkAreaContextTestUtil.builder();

  @BeforeEach
  void setUp() {
    testInstant = Instant.now();
    serviceUserDetail = ServiceUserDetailTestUtil.newBuilder().build();

    licence1 = LicenceTestUtil.builder()
        .withId(1)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicenceReference("P001")
        .build();
    scheduleWorkProgrammeApplicationDetail1 = createScheduleWorkProgrammeApplicationDetail(licence1, testInstant, "LMS/EEA/001");

    licence2 = LicenceTestUtil.builder()
        .withId(2)
        .withLicenceType(LicenceType.CARBON_STORAGE)
        .withLicenceReference("CS002")
        .build();
    scheduleWorkProgrammeApplicationDetail2 = createScheduleWorkProgrammeApplicationDetail(licence2, testInstant.minus(1, ChronoUnit.HOURS), "LMS/EEA/002");

    contextBuilder.withViewedItems(List.of());
    when(energyPortalUserService.getEnergyPortalUserMap(any(), any())).thenReturn(Map.of());
  }

  @Test
  void getAllWorkItems_unfiltered() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        any(ScheduleWorkProgrammeApplicationDetail.class), anyMap(), anySet())).thenReturn(true);

    var org1 = "Org 1";
    var org2 = "Org 2";
    var orgList1 = List.of(org1, org2);
    var orgList2 = List.of(org1);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, org1), new OrganisationUnit(2, org2)),
            licence2, List.of(new OrganisationUnit(3, org1))
        ));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView1 = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList1))
        .addStringValue("Status", scheduleWorkProgrammeApplicationDetail1.getStatus().getDisplayName())
        .addStringValue("Steward", "Not allocated")
        .build();
    var summaryDataView2 = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence2.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList2))
        .addStringValue("Status", scheduleWorkProgrammeApplicationDetail2.getStatus().getDisplayName())
        .addStringValue("Steward", "Not allocated")
        .build();

    assertThat(workAreaItems)
        .extracting(
            SearchResultItem::id,
            SearchResultItem::linkHeadingText,
            SearchResultItem::linkHeadingUrl,
            SearchResultItem::captionText,
            SearchResultItem::dataItemRows,
            SearchResultItem::transactionDatetime
        )
        .containsExactly(
            tuple(
                scheduleWorkProgrammeApplicationDetail1.getId().toString(),
                String.format("%s - %s", licence1.getLicenceReference(), ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
                    .getTaskList(scheduleWorkProgrammeApplicationDetail1.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant)),
                List.of(summaryDataView1),
                testInstant
            ),
            tuple(
                scheduleWorkProgrammeApplicationDetail2.getId().toString(),
                String.format("%s - %s", licence2.getLicenceReference(), ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
                    .getTaskList(scheduleWorkProgrammeApplicationDetail2.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant.minus(1, ChronoUnit.HOURS))),
                List.of(summaryDataView2),
                testInstant.minus(1, ChronoUnit.HOURS)
            )
        );
  }

  @Test
  void getAllWorkItems_whenDraftAndUserCannotEdit_linksToOverview() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(scheduleWorkProgrammeApplicationDetail1), anyMap(), anySet())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        eq(scheduleWorkProgrammeApplicationDetail1), anyMap(), anySet())).thenReturn(false);

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::linkHeadingUrl)
        .containsExactly(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
            .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, null, null)));
  }

  @Test
  void getAllWorkItems_whenSubmitted_linksToOverview() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        any(ScheduleWorkProgrammeApplicationDetail.class), anyMap(), anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::linkHeadingUrl)
        .containsExactly(
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, null, null)),
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
                .getTaskList(scheduleWorkProgrammeApplicationDetail2.getId(), null, null))
        );
  }

  @Test
  void getAllWorkItems_whenSubmitted_mapsAllFieldsCorrectly() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, org1))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", org1)
        .addStringValue("Status", ApplicationStatus.SUBMITTED.getDisplayName())
        .addStringValue("Steward", "Not allocated")
        .build();

    assertThat(workAreaItems)
        .extracting(
            SearchResultItem::id,
            SearchResultItem::linkHeadingText,
            SearchResultItem::linkHeadingUrl,
            SearchResultItem::captionText,
            SearchResultItem::dataItemRows,
            SearchResultItem::transactionDatetime
        )
        .containsExactly(
            tuple(
                scheduleWorkProgrammeApplicationDetail1.getId().toString(),
                String.format("%s - %s",
                    scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication().getApplicationReference(),
                    ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                    .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, null, null)),
                String.format("Submitted %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant)),
                List.of(summaryDataView),
                testInstant
            )
        );
  }

  @Test
  void getAllWorkItems_whenIssueDecision_linksToOverview() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.ISSUE_DECISION);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::linkHeadingUrl)
        .containsExactly(
            ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, null, null))
        );
  }

  @Test
  void getAllWorkItems_whenItemNotYetViewed_showsNewBadge() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(true);
  }

  @Test
  void getAllWorkItems_whenItemAlreadyViewed_doesNotShowNewBadge() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withViewedItems(List.of(new WorkAreaItemView(
            scheduleWorkProgrammeApplicationDetail1.getId(),
            WorkAreaDataItemType.SCHEDULE_WORK_PROGRAMME_APPLICATION,
            serviceUserDetail.wuaId()
        )));
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(false);
  }

  @Test
  void getAllWorkItems_whenDraftNotYetViewed_showsNewBadge() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(true);
  }

  @Test
  void getAllWorkItems_whenDraftAlreadyViewed_doesNotShowNewBadge() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withViewedItems(List.of(new WorkAreaItemView(
            scheduleWorkProgrammeApplicationDetail1.getId(),
            WorkAreaDataItemType.SCHEDULE_WORK_PROGRAMME_APPLICATION,
            serviceUserDetail.wuaId()
        )));
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(false);
  }

  @Test
  void getAllWorkItems_whenStewardAllocated_showsStewardName() {
    var stewardWuaId = 456L;
    scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication().setStewardWuaId(stewardWuaId);
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var steward = new EnergyPortalUserJson(stewardWuaId, null, "Jane", "Doe", null, null, true, null, false);
    when(energyPortalUserService.getEnergyPortalUserMap(
        Set.of(WebUserAccountId.from(stewardWuaId)),
        ScheduleAndWorkProgrammeApplicationWorkAreaService.STEWARD_USER_PURPOSE
    ))
        .thenReturn(Map.of(WebUserAccountId.from(stewardWuaId), steward));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", "Org 1")
        .addStringValue("Status", ApplicationStatus.SUBMITTED.getDisplayName())
        .addStringValue("Steward", "Jane Doe")
        .build();

    assertThat(workAreaItems)
        .extracting(SearchResultItem::dataItemRows)
        .containsExactly(List.of(summaryDataView));
  }

  @Test
  void getAllWorkItems_resolvesStewardNamesInOneBatchedCall_notPerItem() {
    var stewardWuaId = 456L;
    scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication().setStewardWuaId(stewardWuaId);
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);
    scheduleWorkProgrammeApplicationDetail2.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail2.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    verify(energyPortalUserService, times(1)).getEnergyPortalUserMap(
        Set.of(WebUserAccountId.from(stewardWuaId)),
        ScheduleAndWorkProgrammeApplicationWorkAreaService.STEWARD_USER_PURPOSE
    );
  }

  @Test
  void getAllWorkItems_whenDraftIsRequestedUpdate_showsUpdateRequestedTagAndDeadline() {
    scheduleWorkProgrammeApplicationDetail1.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    scheduleWorkProgrammeApplicationDetail1.setVersionNumber(2);
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet())).thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    var item = workAreaItems.get(0);
    assertThat(item.tagText()).isEqualTo("Update requested");
    assertThat(item.hasNewLabel()).isFalse();
    assertThat(item.dataItemRows().get(0).keyValues())
        .filteredOn(keyValue -> keyValue.key().equals("Update deadline"))
        .extracting(SummaryKeyValue::summaryValueData)
        .containsExactly(List.of(DateFormatUtil.convertToDisplayText(LocalDate.of(2026, Month.DECEMBER, 1))));
  }

  @Test
  void getAllWorkItems_whenIndustryUserAndOpenFurtherInformationRequest_showsRequestTagAndDeadline() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);
    var applicationId = scheduleWorkProgrammeApplicationDetail1.getApplication().getId();
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationId);
    request.setDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    when(applicationWorkAreaService.getOpenFurtherInformationRequests(List.of(scheduleWorkProgrammeApplicationDetail1)))
        .thenReturn(Map.of(applicationId, request));
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    var item = workAreaItems.get(0);
    assertThat(item.tagText()).isEqualTo("Further information requested");
    assertThat(item.hasNewLabel()).isFalse();
    assertThat(item.linkHeadingUrl()).isEqualTo(ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, OverviewTab.FURTHER_INFORMATION_REQUESTS, null)));
    assertThat(item.dataItemRows().get(0).keyValues())
        .filteredOn(keyValue -> keyValue.key().equals("Request deadline"))
        .extracting(SummaryKeyValue::summaryValueData)
        .containsExactly(List.of(DateFormatUtil.convertToDisplayText(LocalDate.of(2026, Month.DECEMBER, 1))));
  }

  @Test
  void getAllWorkItems_whenRegulatorAndOpenFurtherInformationRequest_showsRequestTag() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);
    var applicationId = scheduleWorkProgrammeApplicationDetail1.getApplication().getId();
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationId);
    request.setDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(applicationWorkAreaService.getOpenFurtherInformationRequests(List.of(scheduleWorkProgrammeApplicationDetail1)))
        .thenReturn(Map.of(applicationId, request));
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    assertThat(workAreaItems.get(0).tagText()).isEqualTo("Further information requested");
  }

  @Test
  void getAllWorkItems_whenApplicationHasSeveralVersions_onlyShowsLatestVersion() {
    var earlierVersion = createScheduleWorkProgrammeApplicationDetail(licence1, testInstant, "LMS/EEA/001");
    earlierVersion.setScheduleWorkProgrammeApplication(scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication());
    earlierVersion.setVersionNumber(1);
    scheduleWorkProgrammeApplicationDetail1.setVersionNumber(2);
    scheduleWorkProgrammeApplicationDetail1.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, earlierVersion));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getAllWorkItems_whenRegulatorCannotSeeUpdateDraft_showsLatestSubmittedVersion() {
    var earlierVersion = createScheduleWorkProgrammeApplicationDetail(licence1, testInstant, "LMS/EEA/001");
    earlierVersion.setScheduleWorkProgrammeApplication(scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication());
    earlierVersion.setStatus(ApplicationStatus.SUBMITTED);
    earlierVersion.setSubmittedDatetime(testInstant);
    earlierVersion.setVersionNumber(1);
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.DRAFT);
    scheduleWorkProgrammeApplicationDetail1.setVersionNumber(2);
    scheduleWorkProgrammeApplicationDetail1.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, earlierVersion));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, false);
    mockUserHasAccessToApplication(earlierVersion, false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorAllWork(eq(earlierVersion), any(Long.class), anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(earlierVersion.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByLicenceReference() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        any(ScheduleWorkProgrammeApplicationDetail.class), anyMap(), anySet())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenceReference("2");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence2.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", org1))
        .addStringValue("Status", scheduleWorkProgrammeApplicationDetail2.getStatus().getDisplayName())
        .addStringValue("Steward", "Not allocated")
        .build();

    assertThat(workAreaItems)
        .extracting(
            SearchResultItem::id,
            SearchResultItem::linkHeadingText,
            SearchResultItem::linkHeadingUrl,
            SearchResultItem::captionText,
            SearchResultItem::dataItemRows,
            SearchResultItem::transactionDatetime
        )
        .containsExactly(
            tuple(
                scheduleWorkProgrammeApplicationDetail2.getId().toString(),
                String.format("%s - %s", licence2.getLicenceReference(), ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
                    .getTaskList(scheduleWorkProgrammeApplicationDetail2.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant.minus(1, ChronoUnit.HOURS))),
                List.of(summaryDataView),
                testInstant.minus(1, ChronoUnit.HOURS)
            )
        );
  }

  @Test
  void getAllWorkItems_filteredByLicenceType() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenceTypes(List.of(LicenceType.CARBON_STORAGE.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByLicenseeOrgUnitId_matching() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenseeOrgUnitId(2);
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByLicenseeOrgGroupId_matching() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));
    contextBuilder.withLicenseeGroupOrganisationUnitIds(List.of(1));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenseeOrgGroupId(99);
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByApplicationReference() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationReference("001");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getAllWorkItems_whenDraftHasNoApplicationReferenceYet_andApplicationReferenceFilterSet_thenExcludedWithoutError() {
    scheduleWorkProgrammeApplicationDetail1.getScheduleWorkProgrammeApplication().setApplicationReference(null);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationReference("EEA");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByApplicationType_matching() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationTypes(List.of(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactlyInAnyOrder(
            scheduleWorkProgrammeApplicationDetail1.getId().toString(),
            scheduleWorkProgrammeApplicationDetail2.getId().toString()
        );
  }

  @Test
  void getAllWorkItems_filteredByApplicationType_nonMatching_thenExcluded() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationTypes(List.of(ApplicationType.CONTINUATION_APPLICATION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByApplicationStatus_matching() {
    scheduleWorkProgrammeApplicationDetail2.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail2.setSubmittedDatetime(testInstant.minus(1, ChronoUnit.HOURS));

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationStatuses(List.of(ApplicationStatus.SUBMITTED.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByApplicationStatus_nonMatching_thenExcluded() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationStatuses(List.of(ApplicationStatus.ISSUE_DECISION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByUser_userHasAccessToApplication() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        eq(scheduleWorkProgrammeApplicationDetail1), anyMap(), anySet())).thenReturn(true);

    var org1 = "Org 1";
    var org2 = "Org 2";
    var orgList1 = List.of(org1, org2);

    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, org1), new OrganisationUnit(2, org2))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList1))
        .addStringValue("Status", scheduleWorkProgrammeApplicationDetail1.getStatus().getDisplayName())
        .addStringValue("Steward", "Not allocated")
        .build();

    assertThat(workAreaItems)
        .extracting(
            SearchResultItem::id,
            SearchResultItem::linkHeadingText,
            SearchResultItem::linkHeadingUrl,
            SearchResultItem::captionText,
            SearchResultItem::dataItemRows,
            SearchResultItem::transactionDatetime
        )
        .containsExactly(
            tuple(
                scheduleWorkProgrammeApplicationDetail1.getId().toString(),
                String.format("%s - %s", licence1.getLicenceReference(), ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationTaskListController.class)
                    .getTaskList(scheduleWorkProgrammeApplicationDetail1.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant)),
                List.of(summaryDataView),
                testInstant
            )
        );
  }

  @Test
  void getAllWorkItems_filteredByUser_isDecisionIssuer() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));

    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, true);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, org1))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id, SearchResultItem::linkHeadingUrl)
        .containsExactly(
            tuple(
                scheduleWorkProgrammeApplicationDetail1.getId().toString(),
                ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
                    .renderOverview(scheduleWorkProgrammeApplicationDetail1.getId(), null, null, null, null))
            )
        );
  }

  @Test
  void getAllWorkItems_whenRegulatorHasAllWorkAccess_isIncluded() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, false);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorAllWork(eq(scheduleWorkProgrammeApplicationDetail1), any(Long.class), anySet()))
        .thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getAllWorkItems_whenRegulatorHasNoAllWorkAccess_isExcluded() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorAllWork(eq(scheduleWorkProgrammeApplicationDetail1), any(Long.class), anySet())).thenReturn(false);

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getMyWorkItems_whenRegulatorHasMyWorkAccess_isIncluded() {
    scheduleWorkProgrammeApplicationDetail1.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail1.setSubmittedDatetime(testInstant);

    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorMyWork(
        eq(scheduleWorkProgrammeApplicationDetail1), eq(serviceUserDetail.wuaId()), anySet()))
        .thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getAllWorkItems_whenDraftAndIsRegulator_isExcluded() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail1, false);
    mockUserHasAccessToApplication(scheduleWorkProgrammeApplicationDetail2, false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  private void mockUserHasAccessToApplication(ScheduleWorkProgrammeApplicationDetail applicationDetail,
                                              boolean hasAccess) {
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(applicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(hasAccess);
  }

  private ScheduleWorkProgrammeApplicationDetail createScheduleWorkProgrammeApplicationDetail(Licence licence, Instant time,
                                                                                              String applicationReference
  ) {
    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(licence);
    var licenceScheduleDetail = LicenceScheduleTestUtil.licenceScheduleDetailBuilder(licenceSchedule)
        .withId(UUID.randomUUID())
        .withCreatedInstant(time)
        .build();

    var scheduleWorkProgrammeApplication = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplication(licenceScheduleDetail);
    return ScheduleWorkProgrammeApplicationDetailTestUtil
        .builder()
        .withId(UUID.randomUUID())
        .withCreatedDate(time)
        .withStatus(ApplicationStatus.DRAFT)
        .withApplicationReference(applicationReference)
        .withScheduleWorkProgrammeApplication(scheduleWorkProgrammeApplication)
        .build();
  }

  @Test
  void getMyWorkItems_whenApplicationisIndustryMyWork_returnsOnlyThatApplication() {
    mockApplications();
    when(applicationWorkAreaService.isIndustryMyWork(eq(scheduleWorkProgrammeApplicationDetail1), anyMap(), eq(serviceUserDetail.wuaId()), anySet())).thenReturn(true);
    when(applicationWorkAreaService.isIndustryMyWork(eq(scheduleWorkProgrammeApplicationDetail2), anyMap(), eq(serviceUserDetail.wuaId()), anySet())).thenReturn(false);
    mockViewAccess();

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).extracting(SearchResultItem::id).containsExactly(scheduleWorkProgrammeApplicationDetail1.getId().toString());
  }

  @Test
  void getMyWorkItems_whenNoApplicationisIndustryMyWork_returnsNothing() {
    mockApplications();

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getMyWorkItems_whenRegulatorApplicationIsOnlyAllWork_isExcludedFromMyWorkOnly() {
    scheduleWorkProgrammeApplicationDetail2.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail2.setSubmittedDatetime(testInstant);
    mockApplications();
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorMyWork(
        eq(scheduleWorkProgrammeApplicationDetail2), eq(serviceUserDetail.wuaId()), anySet()))
        .thenReturn(false);
    when(applicationWorkAreaService.isRegulatorAllWork(eq(scheduleWorkProgrammeApplicationDetail2), any(Long.class), anySet()))
        .thenReturn(true);

    var myWorkItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);
    var allWorkItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(myWorkItems).isEmpty();
    assertThat(allWorkItems).extracting(SearchResultItem::id).containsExactly(scheduleWorkProgrammeApplicationDetail2.getId().toString());
  }

  private void mockApplications() {
    when(scheduleWorkProgrammeApplicationService.getAllScheduleWorkProgrammeApplicationDetailsByStatuses(anySet()))
        .thenReturn(List.of(scheduleWorkProgrammeApplicationDetail1, scheduleWorkProgrammeApplicationDetail2));
  }

  private void mockViewAccess() {
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
  }

  private List<SearchResultItem> getMyWorkItems(WorkAreaFilterForm workAreaFilterForm, ServiceUserDetail serviceUserDetail) {
    return scheduleAndWorkProgrammeApplicationWorkAreaService.loadSection(workAreaFilterForm, serviceUserDetail, WorkAreaScope.MY_WORK).buildItems(contextBuilder.build());
  }

  private List<SearchResultItem> getAllWorkItems(WorkAreaFilterForm workAreaFilterForm, ServiceUserDetail serviceUserDetail) {
    return scheduleAndWorkProgrammeApplicationWorkAreaService.loadSection(workAreaFilterForm, serviceUserDetail, WorkAreaScope.ALL_WORK).buildItems(contextBuilder.build());
  }
}
