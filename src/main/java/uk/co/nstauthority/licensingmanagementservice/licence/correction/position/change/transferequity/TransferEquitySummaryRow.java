package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity;

import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityHoldingView;

public record TransferEquitySummaryRow(
    TransferEquityHoldingView view,
    String removeUrl,
    String withdrawUrl,
    boolean withdrawApplicable
) {
}
