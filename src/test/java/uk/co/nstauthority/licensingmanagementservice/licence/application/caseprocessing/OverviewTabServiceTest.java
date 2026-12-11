package uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestSummaryService;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@ExtendWith(MockitoExtension.class)
class OverviewTabServiceTest {

  private static final UUID APPLICATION_ID = UUID.randomUUID();
  private static final List<OverviewTab> APPLICATION_TABS = List.of(OverviewTab.OVERVIEW, OverviewTab.LETTER);

  @Mock
  private FurtherInformationRequestSummaryService furtherInformationRequestSummaryService;

  @InjectMocks
  private OverviewTabService overviewTabService;

  @Test
  void getOverviewTabs_whenNoRequestsAndNotRegulator_thenOnlyApplicationTabs() {
    when(furtherInformationRequestSummaryService.getSummaryCardsLatestFirst(APPLICATION_ID, true)).thenReturn(List.of());

    var result = overviewTabService.getOverviewTabs(APPLICATION_ID, false, APPLICATION_TABS);

    assertThat(result).isEqualTo(new OverviewTabs(APPLICATION_TABS, List.of()));
  }

  @Test
  void getOverviewTabs_whenRequestsAndNotRegulator_thenFirTabAddedAndRespondAllowed() {
    var cards = List.of(card("Open"));
    when(furtherInformationRequestSummaryService.getSummaryCardsLatestFirst(APPLICATION_ID, true)).thenReturn(cards);

    var result = overviewTabService.getOverviewTabs(APPLICATION_ID, false, APPLICATION_TABS);

    var expected = new OverviewTabs(
        List.of(OverviewTab.OVERVIEW, OverviewTab.LETTER, OverviewTab.FURTHER_INFORMATION_REQUESTS),
        cards
    );
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void getOverviewTabs_whenRequestsAndRegulator_thenFirAndCaseEventsTabsAddedAndRespondNotAllowed() {
    var cards = List.of(card("Open"));
    when(furtherInformationRequestSummaryService.getSummaryCardsLatestFirst(APPLICATION_ID, false)).thenReturn(cards);

    var result = overviewTabService.getOverviewTabs(APPLICATION_ID, true, APPLICATION_TABS);

    var expected = new OverviewTabs(
        List.of(
            OverviewTab.OVERVIEW,
            OverviewTab.LETTER,
            OverviewTab.FURTHER_INFORMATION_REQUESTS,
            OverviewTab.CASE_EVENTS
        ),
        cards
    );
    assertThat(result).isEqualTo(expected);
  }

  private static SummaryCard card(String status) {
    return SummaryCard.simpleSummaryCardWithHeading(
        "Further information request",
        SummaryDataView.newStringKeyValue("Status", status)
    );
  }
}
