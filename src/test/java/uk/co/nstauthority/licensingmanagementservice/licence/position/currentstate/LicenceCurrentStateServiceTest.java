package uk.co.nstauthority.licensingmanagementservice.licence.position.currentstate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LicenceCurrentStateServiceTest {

  private static final int LEGAL_ENTITY_ID = 1;

  @Mock
  private LicenceStateSnapshotLoader licenceStateSnapshotLoader;

  @InjectMocks
  private LicenceCurrentStateService licenceCurrentStateService;

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenNoSnapshotBuilt_thenBuildsSnapshot() {
    when(licenceStateSnapshotLoader.countAuditRows()).thenReturn(5L);
    when(licenceStateSnapshotLoader.load()).thenReturn(snapshot(5L, Set.of(10)));

    var result = licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of(LEGAL_ENTITY_ID));

    assertThat(result).isEqualTo(Set.of(10));
  }

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenAuditRowCountUnchanged_thenReusesSnapshot() {
    when(licenceStateSnapshotLoader.countAuditRows()).thenReturn(5L);
    when(licenceStateSnapshotLoader.load()).thenReturn(snapshot(5L, Set.of(10)));
    licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of(LEGAL_ENTITY_ID));

    var result = licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of(LEGAL_ENTITY_ID));

    assertThat(result).isEqualTo(Set.of(10));
    verify(licenceStateSnapshotLoader, times(1)).load();
  }

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenAuditRowCountChanged_thenRebuildsSnapshot() {
    when(licenceStateSnapshotLoader.countAuditRows()).thenReturn(5L, 6L);
    when(licenceStateSnapshotLoader.load()).thenReturn(snapshot(5L, Set.of(10)), snapshot(6L, Set.of(10, 20)));
    licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of(LEGAL_ENTITY_ID));

    var result = licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of(LEGAL_ENTITY_ID));

    assertThat(result).isEqualTo(Set.of(10, 20));
  }

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenBuildFails_thenThrows() {
    var cause = new IllegalStateException("unreadable change");
    when(licenceStateSnapshotLoader.countAuditRows()).thenReturn(5L);
    when(licenceStateSnapshotLoader.load()).thenThrow(cause);
    var legalEntityIds = List.of(LEGAL_ENTITY_ID);

    assertThatThrownBy(() -> licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(legalEntityIds))
        .isInstanceOf(IllegalStateException.class)
        .hasCause(cause);
  }

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenPreviousBuildFailed_thenBuildsAgain() {
    when(licenceStateSnapshotLoader.countAuditRows()).thenReturn(5L);
    when(licenceStateSnapshotLoader.load())
        .thenThrow(new IllegalStateException("unreadable change"))
        .thenReturn(snapshot(5L, Set.of(10)));
    var legalEntityIds = List.of(LEGAL_ENTITY_ID);
    assertThatThrownBy(() -> licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(legalEntityIds))
        .isInstanceOf(IllegalStateException.class);

    var result = licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(legalEntityIds);

    assertThat(result).isEqualTo(Set.of(10));
  }

  @Test
  void getLicenceIdsInvolvingLegalEntities_whenNoLegalEntities_thenEmptyWithoutBuilding() {
    var result = licenceCurrentStateService.getLicenceIdsInvolvingLegalEntities(List.of());

    assertThat(result).isEmpty();
    verifyNoInteractions(licenceStateSnapshotLoader);
  }

  private static LicenceStateSnapshot snapshot(long auditRowCount, Set<Integer> licenceIds) {
    return new LicenceStateSnapshot(auditRowCount, Map.of(), Map.of(LEGAL_ENTITY_ID, licenceIds));
  }
}
