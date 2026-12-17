package uk.co.nstauthority.licensingmanagementservice.workarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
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
import uk.co.nstauthority.licensingmanagementservice.licence.application.letter.ApplicationLetterController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.tasklist.LicenceContinuationApplicationTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryKeyValue;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaItemView;

@ExtendWith(MockitoExtension.class)
class ContinuationApplicationWorkAreaServiceTest {

  @Mock
  private RegulatorRoleService regulatorRoleService;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private ApplicationWorkAreaService applicationWorkAreaService;

  @Mock
  private LicenceContinuationService licenceContinuationService;

  @Mock
  private ApplicationAccessService applicationAccessService;

  @InjectMocks
  private ContinuationApplicationWorkAreaService continuationApplicationWorkAreaService;

  private Licence licence1, licence2;
  private LicenceContinuationApplicationDetail licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2;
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
        .withLicenceReference("P1")
        .build();

    var scheduleDetail1 = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(licence1)
    );

    licenceContinuationApplicationDetail = LicenceContinuationApplicationTestUtil
        .createLicenceContinuationApplicationDetail(scheduleDetail1);
    licenceContinuationApplicationDetail.setCreatedDatetime(testInstant);
    licenceContinuationApplicationDetail.getLicenceContinuationApplication().setApplicationReference("LMS/CA/001");

    licence2 = LicenceTestUtil.builder()
        .withId(2)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicenceReference("P2")
        .build();

    var scheduleDetail2 = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(licence2)
    );

    licenceContinuationApplicationDetail2 = LicenceContinuationApplicationTestUtil
        .createLicenceContinuationApplicationDetail(scheduleDetail2);
    licenceContinuationApplicationDetail2.setCreatedDatetime(testInstant.minus(1, ChronoUnit.HOURS));
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.SUBMITTED);
    licenceContinuationApplicationDetail2.setSubmittedDatetime(testInstant.plus(1, ChronoUnit.HOURS));
    licenceContinuationApplicationDetail2.getLicenceContinuationApplication().setApplicationReference("LMS/CA/002");

    contextBuilder.withViewedItems(List.of());
  }

  @Test
  void getAllWorkItems_unfiltered() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        any(LicenceContinuationApplicationDetail.class), anyMap(), anySet())).thenReturn(true);

    var org1 = "Org 1";
    var org2 = "Org 2";
    var orgList1 = List.of(org1, org2);
    var orgList2 = List.of(org1);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, org1), new OrganisationUnit(2, org2)),
            licence2, List.of(new OrganisationUnit(3, org1))
        ));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView1 = SummaryDataView
        .newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList1))
        .addStringValue("Status", licenceContinuationApplicationDetail.getStatus().getDisplayName())
        .build();
    var summaryDataView2 = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence2.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList2))
        .addStringValue("Status", licenceContinuationApplicationDetail2.getStatus().getDisplayName())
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
                licenceContinuationApplicationDetail.getId().toString(),
                String.format("%s - %s", licence1.getLicenceReference(), ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(LicenceContinuationApplicationTaskListController.class).getTaskList(licenceContinuationApplicationDetail.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant)),
                List.of(summaryDataView1),
                testInstant
            ),
            tuple(
                licenceContinuationApplicationDetail2.getId().toString(),
                String.format("%s - %s", "LMS/CA/002", ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class).renderOverview(licenceContinuationApplicationDetail2.getId(), null, null, null, null)),
                String.format("Submitted %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant.plus(1, ChronoUnit.HOURS))),
                List.of(summaryDataView2),
                testInstant.plus(1, ChronoUnit.HOURS)
            )
        );
  }

  @Test
  void getAllWorkItems_whenDraftAndUserCannotEdit_linksToOverview() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail), anyMap(), anySet())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        eq(licenceContinuationApplicationDetail), anyMap(), anySet())).thenReturn(false);

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::linkHeadingUrl)
        .containsExactly(ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
            .renderOverview(licenceContinuationApplicationDetail.getId(), null, null, null, null)));
  }

  @Test
  void getAllWorkItems_filteredByLicenceReference() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";

    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(3, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenceReference("2");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence2.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", org1))
        .addStringValue("Status", licenceContinuationApplicationDetail2.getStatus().getDisplayName())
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
                licenceContinuationApplicationDetail2.getId().toString(),
                String.format("%s - %s", "LMS/CA/002", ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class).renderOverview(licenceContinuationApplicationDetail2.getId(), null, null, null, null)),
                String.format("Submitted %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant.plus(1, ChronoUnit.HOURS))),
                List.of(summaryDataView),
                testInstant.plus(1, ChronoUnit.HOURS)
            )
        );
  }

  @Test
  void getAllWorkItems_filteredByLicenceType() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    licence1.setType(LicenceType.CARBON_STORAGE);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenceTypes(List.of(LicenceType.CARBON_STORAGE.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByLicenseeOrgUnitId_matching() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenseeOrgUnitId(1);
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByLicenseeOrgGroupId_matching() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));
    contextBuilder.withLicenseeGroupOrganisationUnitIds(List.of(2));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setLicenseeOrgGroupId(99);
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByApplicationReference() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationReference("002");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_whenDraftHasNoApplicationReferenceYet_andApplicationReferenceFilterSet_thenExcludedWithoutError() {
    licenceContinuationApplicationDetail.getLicenceContinuationApplication().setApplicationReference(null);

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationReference("CA");
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByApplicationType_matching() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, "Org 1")),
            licence2, List.of(new OrganisationUnit(2, "Org 2"))
        ));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationTypes(List.of(ApplicationType.CONTINUATION_APPLICATION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactlyInAnyOrder(
            licenceContinuationApplicationDetail.getId().toString(),
            licenceContinuationApplicationDetail2.getId().toString()
        );
  }

  @Test
  void getAllWorkItems_filteredByApplicationType_nonMatching_thenExcluded() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationTypes(List.of(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByApplicationStatus_matching() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);

    var org1 = "Org 1";
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationStatuses(List.of(ApplicationStatus.SUBMITTED.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_filteredByApplicationStatus_nonMatching_thenExcluded() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    var workAreaFilter = new WorkAreaFilterForm();
    workAreaFilter.setApplicationStatuses(List.of(ApplicationStatus.ISSUE_DECISION.name()));
    var workAreaItems = getAllWorkItems(workAreaFilter, serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_filteredByUser() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(true);

    when(applicationAccessService.userHasIndustryEditAccessToApplication(
        eq(licenceContinuationApplicationDetail), anyMap(), anySet()
    )).thenReturn(true);

    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail2),
        anyMap(),
        anySet()
    )).thenReturn(false);

    var org1 = "Org 1";
    var org2 = "Org 2";
    var orgList1 = List.of(org1, org2);

    contextBuilder.withLicenseesByLicence(Map.of(
            licence1, List.of(new OrganisationUnit(1, org1), new OrganisationUnit(2, org2)),
            licence2, List.of(new OrganisationUnit(3, org1))
        ));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence1.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", orgList1))
        .addStringValue("Status", licenceContinuationApplicationDetail.getStatus().getDisplayName())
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
                licenceContinuationApplicationDetail.getId().toString(),
                String.format("%s - %s", licence1.getLicenceReference(), ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(LicenceContinuationApplicationTaskListController.class).getTaskList(licenceContinuationApplicationDetail.getId(), null, null)),
                String.format("Created %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant)),
                List.of(summaryDataView),
                testInstant
            )
        );
  }

  @Test
  void getAllWorkItems_filteredByUser_isContinuationIssuer() {
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.ISSUE_DECISION);
    licenceContinuationApplicationDetail2.setSubmittedDatetime(testInstant.plus(1, ChronoUnit.HOURS));

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    mockRegulatorWithAllWorkAccess();
    when(regulatorRoleService.isContinuationIssuer(anySet())).thenReturn(true);

    var org1 = "Org 1";

    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, org1))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Licence", licence2.getLicenceReference())
        .addStringValue("Licensees", String.join(", ", org1))
        .addStringValue("Status", licenceContinuationApplicationDetail2.getStatus().getDisplayName())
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
                licenceContinuationApplicationDetail2.getId().toString(),
                String.format("%s - %s", "LMS/CA/002", ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
                ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(ApplicationType.CONTINUATION_APPLICATION, licenceContinuationApplicationDetail2.getLicenceContinuationApplication().getId())),
                String.format("Submitted %s", DateFormatUtil.convertToDisplayTextWithTime(testInstant.plus(1, ChronoUnit.HOURS))),
                List.of(summaryDataView),
                testInstant.plus(1, ChronoUnit.HOURS)
            )
        );
  }

  @Test
  void getAllWorkItems_whenIssueDecision_isNotContinuationIssuer_linksToOverview() {
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.ISSUE_DECISION);

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));

    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(false);
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail2),
        anyMap(),
        anySet()
    )).thenReturn(true);

    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::linkHeadingUrl)
        .containsExactly(
            ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
                .renderOverview(licenceContinuationApplicationDetail2.getId(), null, null, null, null))
        );
  }

  @Test
  void getAllWorkItems_whenRegulatorAllWorkRuleMatches_isIncluded() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithAllWorkAccess();
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail2.getId().toString());
  }

  @Test
  void getAllWorkItems_whenDraftAndUserIsRegulator_isExcluded() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_whenRegulatorAllWorkRuleDoesNotMatch_isExcluded() {
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.ISSUE_DECISION);

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithoutIndustryAccess();

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getAllWorkItems_whenItemNotYetViewed_showsNewBadge() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithAllWorkAccess();
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(true);
  }

  @Test
  void getAllWorkItems_whenItemAlreadyViewed_doesNotShowNewBadge() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithAllWorkAccess();
    contextBuilder.withViewedItems(List.of(new WorkAreaItemView(
            licenceContinuationApplicationDetail2.getId(),
            WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION,
            serviceUserDetail.wuaId()
        )));
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(false);
  }

  @Test
  void getAllWorkItems_whenDraftApplicationAlreadyViewed_doesNotShowNewBadge() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));
    contextBuilder.withViewedItems(List.of(new WorkAreaItemView(
            licenceContinuationApplicationDetail.getId(),
            WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION,
            serviceUserDetail.wuaId()
        )));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(false);
  }

  @Test
  void getAllWorkItems_whenDraftApplicationNotYetViewed_showsNewBadge() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(true);
  }

  @Test
  void getAllWorkItems_whenIssueDecisionItemNotYetViewed_showsNewBadge() {
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.ISSUE_DECISION);
    licenceContinuationApplicationDetail2.setSubmittedDatetime(testInstant.plus(1, ChronoUnit.HOURS));

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithAllWorkAccess();
    when(regulatorRoleService.isContinuationIssuer(anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(true);
  }

  @Test
  void getAllWorkItems_whenIssueDecisionItemAlreadyViewed_doesNotShowNewBadge() {
    licenceContinuationApplicationDetail2.setStatus(ApplicationStatus.ISSUE_DECISION);
    licenceContinuationApplicationDetail2.setSubmittedDatetime(testInstant.plus(1, ChronoUnit.HOURS));

    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
    mockRegulatorWithAllWorkAccess();
    when(regulatorRoleService.isContinuationIssuer(anySet())).thenReturn(true);
    // Issuer views are logged against the application id, not the detail id
    contextBuilder.withViewedItems(List.of(new WorkAreaItemView(
            licenceContinuationApplicationDetail2.getLicenceContinuationApplication().getId(),
            WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION,
            serviceUserDetail.wuaId()
        )));
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::hasNewLabel)
        .containsExactly(false);
  }

  @Test
  void getAllWorkItems_whenDraftIsRequestedUpdate_showsUpdateRequestedTagAndDeadline() {
    licenceContinuationApplicationDetail.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    licenceContinuationApplicationDetail.setVersionNumber(2);
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any())).thenReturn(List.of(licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
    when(applicationAccessService.userHasIndustryEditAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    var item = workAreaItems.getFirst();
    assertThat(item.tagText()).isEqualTo("Update requested");
    assertThat(item.hasNewLabel()).isFalse();
    var deadlineValues = item.dataItemRows().getFirst().keyValues().stream()
        .filter(keyValue -> keyValue.key().equals("Update deadline"))
        .map(SummaryKeyValue::summaryValueData)
        .toList();
    assertThat(deadlineValues)
        .containsExactly(List.of(DateFormatUtil.convertToDisplayText(LocalDate.of(2026, Month.DECEMBER, 1))));
  }

  @Test
  void getAllWorkItems_whenIndustryUserAndOpenFurtherInformationRequest_showsRequestTagAndDeadline() {
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    licenceContinuationApplicationDetail.setSubmittedDatetime(testInstant);
    var applicationId = licenceContinuationApplicationDetail.getApplication().getId();
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationId);
    request.setDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any())).thenReturn(List.of(licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
    when(applicationWorkAreaService.getOpenFurtherInformationRequests(List.of(licenceContinuationApplicationDetail)))
        .thenReturn(Map.of(applicationId, request));
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    var item = workAreaItems.getFirst();
    assertThat(item.tagText()).isEqualTo("Further information requested");
    assertThat(item.hasNewLabel()).isFalse();
    assertThat(item.linkHeadingUrl()).isEqualTo(ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
        .renderOverview(licenceContinuationApplicationDetail.getId(), null, null, OverviewTab.FURTHER_INFORMATION_REQUESTS, null)));
    var deadlineValues = item.dataItemRows().getFirst().keyValues().stream()
        .filter(keyValue -> keyValue.key().equals("Request deadline"))
        .map(SummaryKeyValue::summaryValueData)
        .toList();
    assertThat(deadlineValues)
        .containsExactly(List.of(DateFormatUtil.convertToDisplayText(LocalDate.of(2026, Month.DECEMBER, 1))));
  }

  @Test
  void getAllWorkItems_whenRegulatorAndOpenFurtherInformationRequest_showsRequestTag() {
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    licenceContinuationApplicationDetail.setSubmittedDatetime(testInstant);
    var applicationId = licenceContinuationApplicationDetail.getApplication().getId();
    var request = new FurtherInformationRequest();
    request.setApplicationId(applicationId);
    request.setDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(applicationWorkAreaService.getOpenFurtherInformationRequests(List.of(licenceContinuationApplicationDetail)))
        .thenReturn(Map.of(applicationId, request));
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any())).thenReturn(List.of(licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).hasSize(1);
    assertThat(workAreaItems.getFirst().tagText()).isEqualTo("Further information requested");
  }

  @Test
  void getAllWorkItems_whenApplicationHasSeveralVersions_onlyShowsLatestVersion() {
    var earlierVersion = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence1))
    );
    earlierVersion.setLicenceContinuationApplication(licenceContinuationApplicationDetail.getLicenceContinuationApplication());
    earlierVersion.setStatus(ApplicationStatus.SUBMITTED);
    earlierVersion.setSubmittedDatetime(testInstant);
    earlierVersion.setVersionNumber(1);
    licenceContinuationApplicationDetail.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    licenceContinuationApplicationDetail.setVersionNumber(2);
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(earlierVersion, licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), any(), any())).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail.getId().toString());
  }

  @Test
  void getAllWorkItems_whenRegulatorCannotSeeUpdateDraft_showsLatestSubmittedVersion() {
    var earlierVersion = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence1))
    );
    earlierVersion.setLicenceContinuationApplication(licenceContinuationApplicationDetail.getLicenceContinuationApplication());
    earlierVersion.setStatus(ApplicationStatus.SUBMITTED);
    earlierVersion.setSubmittedDatetime(testInstant);
    earlierVersion.setVersionNumber(1);
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.DRAFT);
    licenceContinuationApplicationDetail.setVersionNumber(2);
    licenceContinuationApplicationDetail.setUpdateDeadlineDate(LocalDate.of(2026, Month.DECEMBER, 1));
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(earlierVersion, licenceContinuationApplicationDetail));
    when(applicationAccessService.userHasIndustryViewAccessToApplication(eq(earlierVersion), anyMap(), anySet()))
        .thenReturn(false);
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail), anyMap(), anySet()
    )).thenReturn(false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
    when(applicationWorkAreaService.isRegulatorAllWork(eq(earlierVersion), eq(serviceUserDetail.wuaId()), anySet()))
        .thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence1, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getAllWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(earlierVersion.getId().toString());
  }

  private void mockRegulatorWithoutIndustryAccess() {
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail),
        anyMap(),
        anySet()
    )).thenReturn(false);
    when(applicationAccessService.userHasIndustryViewAccessToApplication(
        eq(licenceContinuationApplicationDetail2),
        anyMap(),
        anySet()
    )).thenReturn(false);
    when(regulatorRoleService.isRegulator(anySet())).thenReturn(true);
  }

  private void mockRegulatorWithAllWorkAccess() {
    mockRegulatorWithoutIndustryAccess();
    when(applicationWorkAreaService.isRegulatorAllWork(
        eq(licenceContinuationApplicationDetail2),
        eq(serviceUserDetail.wuaId()),
        anySet()
    )).thenReturn(true);
  }

  @Test
  void getMyWorkItems_whenApplicationisIndustryMyWork_returnsOnlyThatApplication() {
    mockApplications();
    when(applicationWorkAreaService.isIndustryMyWork(eq(licenceContinuationApplicationDetail), anyMap(), eq(serviceUserDetail.wuaId()), anySet())).thenReturn(true);
    when(applicationWorkAreaService.isIndustryMyWork(eq(licenceContinuationApplicationDetail2), anyMap(), eq(serviceUserDetail.wuaId()), anySet())).thenReturn(false);
    mockViewAccess();

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).extracting(SearchResultItem::id).containsExactly(licenceContinuationApplicationDetail.getId().toString());
  }

  @Test
  void getMyWorkItems_whenNoApplicationisIndustryMyWork_returnsNothing() {
    mockApplications();

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  @Test
  void getMyWorkItems_whenRegulatorMyWorkRuleMatches_isIncluded() {
    mockApplications();
    mockRegulatorWithoutIndustryAccess();
    when(applicationWorkAreaService.isRegulatorMyWork(
        eq(licenceContinuationApplicationDetail2),
        eq(serviceUserDetail.wuaId()),
        anySet()
    )).thenReturn(true);
    contextBuilder.withLicenseesByLicence(Map.of(licence2, List.of(new OrganisationUnit(1, "Org 1"))));

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems)
        .extracting(SearchResultItem::id)
        .containsExactly(licenceContinuationApplicationDetail2.getId().toString());
  }

  @Test
  void getMyWorkItems_whenRegulatorMyWorkRuleDoesNotMatch_isExcluded() {
    mockApplications();
    mockRegulatorWithoutIndustryAccess();

    var workAreaItems = getMyWorkItems(new WorkAreaFilterForm(), serviceUserDetail);

    assertThat(workAreaItems).isEmpty();
  }

  private void mockApplications() {
    when(licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(any()))
        .thenReturn(List.of(licenceContinuationApplicationDetail, licenceContinuationApplicationDetail2));
  }

  private void mockViewAccess() {
    when(applicationAccessService.userHasIndustryViewAccessToApplication(any(), anyMap(), anySet())).thenReturn(true);
  }

  private List<SearchResultItem> getMyWorkItems(WorkAreaFilterForm workAreaFilterForm, ServiceUserDetail serviceUserDetail) {
    return continuationApplicationWorkAreaService.loadSection(workAreaFilterForm, serviceUserDetail, WorkAreaScope.MY_WORK).buildItems(contextBuilder.build());
  }

  private List<SearchResultItem> getAllWorkItems(WorkAreaFilterForm workAreaFilterForm, ServiceUserDetail serviceUserDetail) {
    return continuationApplicationWorkAreaService.loadSection(workAreaFilterForm, serviceUserDetail, WorkAreaScope.ALL_WORK).buildItems(contextBuilder.build());
  }
}
