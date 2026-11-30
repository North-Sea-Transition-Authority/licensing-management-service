package uk.co.nstauthority.licensingmanagementservice.licence.position.change.view;

import java.util.Map;
import java.util.Set;

public class PositionStateTestUtil {

  private Integer administratorId = null;
  private Integer storageOperatorId = null;
  private Integer explorationOperatorId = null;

  public static PositionStateTestUtil newBuilder() {
    return new PositionStateTestUtil();
  }

  public PositionStateTestUtil withAdministratorId(Integer administratorId) {
    this.administratorId = administratorId;
    return this;
  }

  public PositionStateTestUtil withStorageOperatorId(Integer storageOperatorId) {
    this.storageOperatorId = storageOperatorId;
    return this;
  }

  public PositionStateTestUtil withExplorationOperatorId(Integer explorationOperatorId) {
    this.explorationOperatorId = explorationOperatorId;
    return this;
  }

  public LicencePositionState build() {
    return new LicencePositionState(administratorId, storageOperatorId, explorationOperatorId, Set.of(), Map.of(), Map.of(), Map.of(), Map.of());
  }
}
