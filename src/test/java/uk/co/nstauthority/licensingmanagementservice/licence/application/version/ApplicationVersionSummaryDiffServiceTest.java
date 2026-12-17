package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.DiffMode;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummaryDiffService;
import uk.co.nstauthority.licensingmanagementservice.summary.diffing.SummarySectionDiff;

@ExtendWith(MockitoExtension.class)
class ApplicationVersionSummaryDiffServiceTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().build();

  @Mock
  private SummaryDiffService summaryDiffService;

  @Mock
  private SummarySectionsProvider<ScheduleWorkProgrammeApplicationDetail> sectionsProvider;

  private ApplicationVersionSummaryDiffService<ScheduleWorkProgrammeApplicationDetail> diffService;

  private final ScheduleWorkProgrammeApplicationDetail currentDetail =
      ScheduleWorkProgrammeApplicationDetailTestUtil.builder().withVersionNumber(2).build();

  @BeforeEach
  void setUp() {
    diffService = new ApplicationVersionSummaryDiffService<>(
        ScheduleWorkProgrammeApplicationDetail.class,
        summaryDiffService,
        sectionsProvider
    ) {
    };
  }

  @Test
  void diffWithPrevious_whenPreviousVersionExists_thenPreviousIsTheOldSide() {
    var previousDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder().withVersionNumber(1).build();
    var oldSections = List.of(new SummarySection(1, List.of(), SummarySectionDisplay.ACCORDION));
    var newSections = List.of(new SummarySection(2, List.of(), SummarySectionDisplay.ACCORDION));
    var expected = List.of(new SummarySectionDiff(1, SummarySectionDisplay.ACCORDION, List.of()));
    when(sectionsProvider.getSummarySections(previousDetail, USER)).thenReturn(oldSections);
    when(sectionsProvider.getSummarySections(currentDetail, USER)).thenReturn(newSections);
    when(summaryDiffService.diff(oldSections, newSections)).thenReturn(expected);

    var result = diffService.diffWithPrevious(
        currentDetail,
        new ApplicationVersions(Map.of(), Optional.of(previousDetail)),
        DiffMode.DIFF_WITH_PREVIOUS,
        USER
    );

    assertThat(result).contains(expected);
  }

  @Test
  void diffWithPrevious_whenNoPreviousVersion_thenReturnsEmpty() {
    var result = diffService.diffWithPrevious(
        currentDetail,
        new ApplicationVersions(Map.of(), Optional.empty()),
        DiffMode.DIFF_WITH_PREVIOUS,
        USER
    );

    assertThat(result).isEmpty();
  }

  @Test
  void diffWithPrevious_whenNoDiffRequested_thenReturnsEmpty() {
    var previousDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder().withVersionNumber(1).build();

    var result = diffService.diffWithPrevious(
        currentDetail,
        new ApplicationVersions(Map.of(), Optional.of(previousDetail)),
        DiffMode.NO_DIFF,
        USER
    );

    assertThat(result).isEmpty();
  }
}
