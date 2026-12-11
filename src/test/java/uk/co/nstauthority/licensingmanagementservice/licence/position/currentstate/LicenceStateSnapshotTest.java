package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;

class LicenceStateSnapshotTest {

  @Test
  void of() {
    var firstLicencePositions = List.of(
        positionWith(1, PositionChangeTestUtil.newBuilder().withAdministratorOperation(1).build()),
        positionWith(2, PositionChangeTestUtil.newBuilder().withLicenseeOperation(List.of(2), List.of()).build())
    );
    var secondLicencePositions = List.of(
        positionWith(1, PositionChangeTestUtil.newBuilder().withAdministratorOperation(2).build())
    );

    var result = LicenceStateSnapshot.of(5L, Map.of(10, firstLicencePositions, 20, secondLicencePositions));

    assertThat(result).isEqualTo(new LicenceStateSnapshot(
        5L,
        Map.of(
            10, LicencePositionState.EMPTY.withAdministratorId(1).withLicenseeIds(List.of(2), List.of()),
            20, LicencePositionState.EMPTY.withAdministratorId(2)
        ),
        Map.of(
            1, Set.of(10),
            2, Set.of(10, 20)
        )
    ));
  }

  @Test
  void of_whenLicenceStateCannotBeResolved_thenOnlyThatLicenceIsLeftOut() {
    var unresolvableOperation = mock(AdministratorOperation.class);
    when(unresolvableOperation.applyState(LicencePositionState.EMPTY))
        .thenThrow(new IllegalStateException("unresolvable operation"));
    var unresolvablePositions = List.of(
        positionWith(1, PositionChangeTestUtil.newBuilder().withOperations(List.of(unresolvableOperation)).build())
    );
    var resolvablePositions = List.of(
        positionWith(1, PositionChangeTestUtil.newBuilder().withAdministratorOperation(3).build())
    );

    var result = LicenceStateSnapshot.of(5L, Map.of(10, unresolvablePositions, 20, resolvablePositions));

    assertThat(result).isEqualTo(new LicenceStateSnapshot(
        5L,
        Map.of(20, LicencePositionState.EMPTY.withAdministratorId(3)),
        Map.of(3, Set.of(20))
    ));
  }

  @Test
  void getCurrentState() {
    var state = LicencePositionState.EMPTY.withAdministratorId(1);
    var snapshot = new LicenceStateSnapshot(5L, Map.of(10, state), Map.of());

    var result = snapshot.getCurrentState(10);

    assertThat(result).isEqualTo(Optional.of(state));
  }

  @Test
  void getLicenceIdsInvolving() {
    var snapshot = new LicenceStateSnapshot(
        5L,
        Map.of(),
        Map.of(
            1, Set.of(10),
            2, Set.of(10, 20),
            3, Set.of(30)
        )
    );

    var result = snapshot.getLicenceIdsInvolving(List.of(1, 2, 4));

    assertThat(result).isEqualTo(Set.of(10, 20));
  }

  @ParameterizedTest
  @CsvSource({
      "4, false",
      "5, true",
      "6, false"
  })
  void isBuiltFrom(long currentAuditRowCount, boolean expected) {
    var snapshot = new LicenceStateSnapshot(5L, Map.of(), Map.of());

    var result = snapshot.isBuiltFrom(currentAuditRowCount);

    assertThat(result).isEqualTo(expected);
  }

  private static ChronologicalPosition positionWith(
      int order,
      PositionChange change
  ) {
    return ChronologicalPositionTestUtil.newBuilder().withOrder(order).withChanges(List.of(change)).build();
  }
}
