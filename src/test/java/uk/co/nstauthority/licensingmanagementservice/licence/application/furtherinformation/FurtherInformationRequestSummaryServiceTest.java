package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@ExtendWith(MockitoExtension.class)
class FurtherInformationRequestSummaryServiceTest {

  private static final UUID APPLICATION_ID = UUID.randomUUID();
  private static final Instant NOW = Instant.parse("2024-03-01T10:15:30Z");
  private static final Instant EARLIER = NOW.minusSeconds(86400);
  private static final LocalDate DEADLINE = LocalDate.of(2024, Month.APRIL, 1);
  private static final String HEADING = "Further information request";

  @Mock
  private FurtherInformationRequestRepository repository;

  @InjectMocks
  private FurtherInformationRequestSummaryService service;

  @Test
  void getSummaryCardsLatestFirst_whenCanRespond_thenCardPerRequestInRepositoryOrderWithActionOnOpenOnly() {
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(APPLICATION_ID))
        .thenReturn(List.of(respondedRequest(), openRequest()));

    var result = service.getSummaryCardsLatestFirst(APPLICATION_ID, true);

    var expected = List.of(respondedCard(), openCard().withAction(new SummaryCardAction("Respond", "#")));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void getSummaryCardsLatestFirst_whenCannotRespond_thenNoActions() {
    when(repository.findByApplicationIdOrderByRequestedInstantDesc(APPLICATION_ID))
        .thenReturn(List.of(openRequest()));

    var result = service.getSummaryCardsLatestFirst(APPLICATION_ID, false);

    assertThat(result).usingRecursiveComparison().isEqualTo(List.of(openCard()));
  }

  private static FurtherInformationRequest respondedRequest() {
    var request = new FurtherInformationRequest();
    request.setStatus(FurtherInformationRequestStatus.RESPONDED);
    request.setRequestedInstant(NOW);
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason("More detail needed");
    request.setResponse("Here is the detail");
    request.setResponseDate(LocalDate.of(2024, Month.MARCH, 5));
    return request;
  }

  private static FurtherInformationRequest openRequest() {
    var request = new FurtherInformationRequest();
    request.setStatus(FurtherInformationRequestStatus.OPEN);
    request.setRequestedInstant(EARLIER);
    request.setDeadlineDate(DEADLINE);
    request.setRequestReason("Earlier reason");
    return request;
  }

  private static SummaryCard respondedCard() {
    return SummaryCard.simpleSummaryCardWithHeading(HEADING, SummaryDataView.newBuilder()
        .addStringValue("Status", "Responded")
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(NOW))
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", "More detail needed")
        .addStringValue("Response", "Here is the detail")
        .addStringValue("Responded on", "5 March 2024")
        .build());
  }

  private static SummaryCard openCard() {
    return SummaryCard.simpleSummaryCardWithHeading(HEADING, SummaryDataView.newBuilder()
        .addStringValue("Status", "Open")
        .addStringValue("Requested on", DateFormatUtil.convertToDisplayTextWithTime(EARLIER))
        .addStringValue("Response deadline", "1 April 2024")
        .addStringValue("Reason for request", "Earlier reason")
        .build());
  }
}
