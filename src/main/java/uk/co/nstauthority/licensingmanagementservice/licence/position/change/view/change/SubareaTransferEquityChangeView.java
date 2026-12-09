package uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change;

import jakarta.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;

public record SubareaTransferEquityChangeView(
    String subareaLabel,
    List<TransferEquityChangeHoldingView> holdings,
    @Nullable String changeType,
    ChangeViewUrls urls
) implements LicencePositionChangeView {

  @Override
  public String type() {
    return LicenceOperation.SUBAREA_TRANSFER_EQUITY;
  }

  @Override
  public LicencePositionChangeView merge(LicencePositionChangeView other) {
    var otherView = (SubareaTransferEquityChangeView) other;
    var combined = new ArrayList<>(holdings);
    combined.addAll(otherView.holdings());
    return new SubareaTransferEquityChangeView(subareaLabel, combined, changeType, urls.merge(otherView.urls()));
  }
}
