package uk.co.nstauthority.licensingmanagementservice.summary;

import java.util.List;
import java.util.stream.Stream;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.Tag;

public record SummaryCard(
    String displayName,
    SummaryCardType summaryCardType,
    Object summaryData,
    List<SummaryCardAction> actions,
    Tag tag
) {

  public static SummaryCard simpleSummaryCardWithHeading(String displayName,
                                                         SummaryDataView summaryData) {
    return new SummaryCard(
        displayName,
        SummaryCardType.SIMPLE_SUMMARY,
        summaryData,
        List.of(),
        null
    );
  }

  public static SummaryCard simpleSummaryCard(SummaryDataView summaryData) {
    return simpleSummaryCardWithHeading(null, summaryData);
  }

  public static SummaryCard emptySummaryCard() {
    return new SummaryCard(
        null,
        SummaryCardType.EMPTY_SUMMARY,
        null,
        List.of(),
        null
    );
  }

  public static List<SummaryCard> emptySummaryCardList() {
    return List.of(emptySummaryCard());
  }

  public static SummaryCard tableSummaryCardWithHeading(
      String displayName,
      SummaryTableView summaryData
  ) {
    return new SummaryCard(
        displayName,
        SummaryCardType.TABLE_SUMMARY,
        summaryData,
        List.of(),
        null
    );
  }

  public static SummaryCard tableSummaryCard(SummaryTableView summaryData) {
    return tableSummaryCardWithHeading(null, summaryData);
  }

  public static SummaryCard filesSummaryCardWithHeading(String heading, List<SummaryFileView> fileViews) {
    return new SummaryCard(
        heading,
        SummaryCardType.FILES_SUMMARY,
        fileViews,
        List.of(),
        null
    );
  }

  public static SummaryCard filesAndDetailsSummaryCard(
      String heading,
      SummaryFileAndDetailsView summaryFileAndDetailsView
  ) {
    return new SummaryCard(
        heading,
        SummaryCardType.FILES_AND_DETAILS_SUMMARY,
        summaryFileAndDetailsView,
        List.of(),
        null
    );
  }

  public SummaryCard withAction(SummaryCardAction action) {
    return new SummaryCard(
        displayName,
        summaryCardType,
        summaryData,
        Stream.concat(actions.stream(), Stream.of(action)).toList(),
        tag
    );
  }

  public SummaryCard withTag(Tag tag) {
    return new SummaryCard(displayName, summaryCardType, summaryData, actions, tag);
  }
}
