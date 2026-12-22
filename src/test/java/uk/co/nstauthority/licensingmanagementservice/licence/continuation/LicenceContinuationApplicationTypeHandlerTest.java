package uk.co.nstauthority.licensingmanagementservice.licence.continuation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ExtendWith(MockitoExtension.class)
class LicenceContinuationApplicationTypeHandlerTest {

  private static final LocalDate DEADLINE = LocalDate.of(2026, Month.DECEMBER, 1);

  @Mock
  private LicenceContinuationService licenceContinuationService;

  @Mock
  private LicenceContinuationActionService licenceContinuationActionService;

  @Mock
  private LicenceContinuationApplicationDetailDuplicationService duplicationService;

  @Mock
  private LicenceContinuationApplicationDetailRepository detailRepository;

  @InjectMocks
  private LicenceContinuationApplicationTypeHandler handler;

  @ParameterizedTest
  @CsvSource({
      "ADD_CASE_NOTE, ADD_CASE_NOTE",
      "REQUEST_UPDATE, REQUEST_UPDATE",
      "WITHDRAW, WITHDRAW_CONTINUATION"
  })
  void userCanUseAction_checksTheMatchingContinuationAction(
      CommonApplicationAction action,
      LicenceContinuationActionItem actionItem
  ) {
    var detail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(licenceContinuationActionService.userCanUseAnyAction(detail, user, List.of(actionItem))).thenReturn(true);

    var result = handler.userCanUseAction(detail, user, action);

    assertThat(result).isTrue();
  }

  @Test
  void getOverviewUrl() {
    var detail = new LicenceContinuationApplicationDetail(UUID.randomUUID());

    var result = handler.getOverviewUrl(detail, OverviewTab.CASE_EVENTS);

    assertThat(result).isEqualTo(ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
        .renderOverview(detail.getId(), null, null, OverviewTab.CASE_EVENTS, null)));
  }

  @Test
  void createUpdateVersion_whenDeadlineGiven_thenSetsDeadlineAndReasonAndSaves() {
    var oldDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    var newDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    when(duplicationService.createNewDraftLicenceContinuationApplicationDetailVersion(oldDetail, user))
        .thenReturn(newDetail);

    var result = handler.createUpdateVersion(oldDetail, user, DEADLINE, "Map is missing");

    assertThat(result).isSameAs(newDetail);
    assertThat(newDetail.getUpdateDeadlineDate()).isEqualTo(DEADLINE);
    assertThat(newDetail.getUpdateReason()).isEqualTo("Map is missing");
    verify(detailRepository).save(newDetail);
  }

  @Test
  void withdraw() {
    var detail = new LicenceContinuationApplicationDetail(UUID.randomUUID());

    handler.withdraw(detail, "No longer needed");

    verify(licenceContinuationService).withdraw(detail, "No longer needed");
  }
}
