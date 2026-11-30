package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.EnumUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

record DeclaredChange(int licenceId, AddPositionChangeType changeType) {

  private static final String SEPARATOR = ":";

  static List<DeclaredChange> fromParams(List<String> params) {
    return params.stream()
        .map(DeclaredChange::fromParam)
        .flatMap(Optional::stream)
        .toList();
  }

  String toParam() {
    return licenceId + SEPARATOR + changeType.name();
  }

  private static Optional<DeclaredChange> fromParam(String param) {
    var parts = param.split(SEPARATOR, -1);
    if (parts.length != 2) {
      return Optional.empty();
    }
    var changeType = EnumUtils.getEnum(AddPositionChangeType.class, parts[1]);
    if (changeType == null) {
      return Optional.empty();
    }
    try {
      return Optional.of(new DeclaredChange(Integer.parseInt(parts[0]), changeType));
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }
}
