package uk.co.fivium.gisframework.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.fivium.gisframework.feature.FeatureTestUtil;

@ExtendWith(MockitoExtension.class)
class CommandJourneyServiceTest {

  @Mock
  private CommandJourneyRepository commandJourneyRepository;

  @Mock
  private FeatureJourneyStateService featureJourneyStateService;

  @Mock
  private OperatorCommandService operatorCommandService;

  @Mock
  private FeatureService featureService;

  @Mock
  private EntityManager entityManager;

  @InjectMocks
  private CommandJourneyService commandJourneyService;

  @Test
  void createAndAssignCommandJourney_createsInitialFeatureJourneyStates() {
    var feature1 = FeatureTestUtil.newBuilder().build();
    var feature2 = FeatureTestUtil.newBuilder().build();
    var savedJourney = new CommandJourney();

    when(commandJourneyRepository.save(any(CommandJourney.class))).thenReturn(savedJourney);

    var result = commandJourneyService.createAndAssignCommandJourney(List.of(feature1, feature2));

    assertThat(result).isEqualTo(savedJourney);
    verify(featureJourneyStateService).createInitialFeatureJourneyStates(savedJourney, List.of(feature1, feature2));
  }

  @Test
  void findExistingCommandJourneyIds() {
    var existingJourney = CommandJourneyTestUtil.newBuilder().withId(UUID.randomUUID()).build();
    var missingJourneyId = UUID.randomUUID();
    var requestedIds = List.of(existingJourney.getId(), missingJourneyId);

    when(commandJourneyRepository.findAllById(requestedIds)).thenReturn(List.of(existingJourney));

    var result = commandJourneyService.findExistingCommandJourneyIds(requestedIds);

    assertThat(result).containsExactly(existingJourney.getId());
  }

  @Test
  void getCommandJourneyOrThrow_whenFound_returnsJourney() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));

    assertThat(commandJourneyService.getCommandJourneyOrThrow(journeyId)).isEqualTo(journey);
  }

  @Test
  void getCommandJourneyOrThrow_whenNotFound_throws() {
    var journeyId = UUID.randomUUID();
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> commandJourneyService.getCommandJourneyOrThrow(journeyId))
        .isInstanceOf(EntityNotFoundException.class);
  }

  @Test
  void getActiveFeatures_delegatesToFeatureJourneyStateService() {
    var journey = new CommandJourney();
    var activeFeature = FeatureTestUtil.newBuilder().build();

    when(featureJourneyStateService.getActiveFeatures(journey)).thenReturn(List.of(activeFeature));

    assertThat(commandJourneyService.getActiveFeatures(journey)).containsExactly(activeFeature);
  }

  @Test
  void getActiveFeaturesByJourneyId_whenJourneyFound_returnsActiveFeatures() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    var activeFeature = FeatureTestUtil.newBuilder().build();

    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(featureJourneyStateService.getActiveFeatures(journey)).thenReturn(List.of(activeFeature));

    assertThat(commandJourneyService.getActiveFeatures(journeyId)).containsExactly(activeFeature);
  }

  @Test
  void getActiveFeaturesByJourneyId_whenJourneyNotFound_throws() {
    var journeyId = UUID.randomUUID();
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> commandJourneyService.getActiveFeatures(journeyId))
        .isInstanceOf(EntityNotFoundException.class);
  }

  @Test
  void deleteCommandJourney_whenJourneyHasCommands_deletesOrphanedFeaturesCommandsStatesAndJourney() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    var command = new OperatorCommand();
    var orphanedFeature = FeatureTestUtil.newBuilder().build();

    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getCommands(journey)).thenReturn(List.of(command));
    when(featureJourneyStateService.deleteFeatureJourneyStatesCreatedByCommands(List.of(command)))
        .thenReturn(List.of(orphanedFeature));

    commandJourneyService.deleteCommandJourney(journeyId);

    verify(featureService).deleteAll(List.of(orphanedFeature));
    verify(operatorCommandService).deleteCommands(List.of(command));
    verify(featureJourneyStateService).deleteAllStatesForJourney(journey);
    verify(commandJourneyRepository).delete(journey);
    verify(entityManager).flush();
  }

  @Test
  void deleteCommandJourney_whenJourneyHasNoCommands_deletesStatesAndJourneyOnly() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();

    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getCommands(journey)).thenReturn(List.of());

    commandJourneyService.deleteCommandJourney(journeyId);

    verify(featureJourneyStateService, never()).deleteFeatureJourneyStatesCreatedByCommands(any());
    verify(featureService, never()).deleteAll(any());
    verify(operatorCommandService, never()).deleteCommands(any());
    verify(featureJourneyStateService).deleteAllStatesForJourney(journey);
    verify(commandJourneyRepository).delete(journey);
    verify(entityManager).flush();
  }

  @Test
  void deleteCommandJourneysHoldingFeatures_deletesEachJourneyHoldingTheFeatures() {
    var feature = FeatureTestUtil.newBuilder().build();
    var firstJourneyId = UUID.randomUUID();
    var secondJourneyId = UUID.randomUUID();
    var firstJourney = new CommandJourney();
    var secondJourney = new CommandJourney();
    when(featureJourneyStateService.findJourneyIdsHoldingFeatures(List.of(feature)))
        .thenReturn(Set.of(firstJourneyId, secondJourneyId));
    when(commandJourneyRepository.findById(firstJourneyId)).thenReturn(Optional.of(firstJourney));
    when(commandJourneyRepository.findById(secondJourneyId)).thenReturn(Optional.of(secondJourney));

    commandJourneyService.deleteCommandJourneysHoldingFeatures(List.of(feature));

    verify(featureJourneyStateService).deleteAllStatesForJourney(firstJourney);
    verify(commandJourneyRepository).delete(firstJourney);
    verify(featureJourneyStateService).deleteAllStatesForJourney(secondJourney);
    verify(commandJourneyRepository).delete(secondJourney);
  }

  @Test
  void deleteCommandJourney_whenJourneyNotFound_throws() {
    var journeyId = UUID.randomUUID();
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> commandJourneyService.deleteCommandJourney(journeyId))
        .isInstanceOf(EntityNotFoundException.class);
  }

  @Test
  void deleteAllExcludingActiveFeatures_whenJourneyHasCommands_deletesSupersededFeaturesCommandsStatesAndJourney() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    var command = new OperatorCommand();
    var supersededFeature = FeatureTestUtil.newBuilder().build();

    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getCommands(journey)).thenReturn(List.of(command));
    when(featureJourneyStateService.deleteInactiveFeatureJourneyStatesCreatedByCommands(List.of(command)))
        .thenReturn(List.of(supersededFeature));

    commandJourneyService.deleteAllExcludingActiveFeatures(journeyId);

    var inOrder = inOrder(featureJourneyStateService, featureService, operatorCommandService, commandJourneyRepository,
        entityManager);
    inOrder.verify(featureJourneyStateService).deleteInactiveFeatureJourneyStatesCreatedByCommands(List.of(command));
    inOrder.verify(featureService).deleteAll(List.of(supersededFeature));
    inOrder.verify(featureJourneyStateService).deleteAllStatesForJourney(journey);
    inOrder.verify(operatorCommandService).deleteCommands(List.of(command));
    inOrder.verify(commandJourneyRepository).delete(journey);
    inOrder.verify(entityManager).flush();
    verify(featureJourneyStateService, never()).deleteFeatureJourneyStatesCreatedByCommands(any());
  }

  @Test
  void deleteAllExcludingActiveFeatures_whenJourneyHasNoCommands_deletesStatesAndJourneyOnly() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();

    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getCommands(journey)).thenReturn(List.of());

    commandJourneyService.deleteAllExcludingActiveFeatures(journeyId);

    verify(featureJourneyStateService, never()).deleteInactiveFeatureJourneyStatesCreatedByCommands(any());
    verify(featureService, never()).deleteAll(any());
    verify(operatorCommandService, never()).deleteCommands(any());
    verify(featureJourneyStateService).deleteAllStatesForJourney(journey);
    verify(commandJourneyRepository).delete(journey);
    verify(entityManager).flush();
  }

  @Test
  void deleteFeaturesNotHeldByAJourney_whenSomeFeaturesAreNotHeld_thenOnlyThoseAreDeleted() {
    var unheldFeature = FeatureTestUtil.newBuilder().build();
    var heldFeature = FeatureTestUtil.newBuilder().build();

    when(featureJourneyStateService.getFeaturesWithoutJourney(List.of(unheldFeature, heldFeature)))
        .thenReturn(List.of(unheldFeature));

    commandJourneyService.deleteFeaturesNotHeldByAJourney(List.of(unheldFeature, heldFeature));

    verify(featureService).deleteAll(List.of(unheldFeature));
  }

  @Test
  void deleteFeaturesNotHeldByAJourney_whenEveryFeatureIsHeld_thenNothingIsDeleted() {
    var heldFeature = FeatureTestUtil.newBuilder().build();

    when(featureJourneyStateService.getFeaturesWithoutJourney(List.of(heldFeature))).thenReturn(List.of());

    commandJourneyService.deleteFeaturesNotHeldByAJourney(List.of(heldFeature));

    verifyNoInteractions(featureService);
  }

  @Test
  void findOrCreateCommandJourneyForFeatures_whenAJourneyContainsAllTheFeatures_returnsExistingJourney() {
    var feature1 = FeatureTestUtil.newBuilder().build();
    var feature2 = FeatureTestUtil.newBuilder().build();
    var journey = new CommandJourney();

    when(featureJourneyStateService.findJourneyForFeature(feature1)).thenReturn(Optional.of(journey));
    when(featureJourneyStateService.getActiveFeatures(journey)).thenReturn(List.of(feature1, feature2));

    assertThat(commandJourneyService.findOrCreateCommandJourneyForFeatures(List.of(feature1, feature2)))
        .isEqualTo(journey);
    verify(commandJourneyRepository, never()).save(any());
  }

  @Test
  void findOrCreateCommandJourneyForFeatures_whenTheExistingJourneyIsMissingAFeature_createsAndAssignsJourney() {
    var feature1 = FeatureTestUtil.newBuilder().build();
    var feature2 = FeatureTestUtil.newBuilder().build();
    var existingJourney = new CommandJourney();
    var savedJourney = new CommandJourney();

    when(featureJourneyStateService.findJourneyForFeature(feature1)).thenReturn(Optional.of(existingJourney));
    when(featureJourneyStateService.getActiveFeatures(existingJourney)).thenReturn(List.of(feature1));
    when(featureJourneyStateService.findJourneyForFeature(feature2)).thenReturn(Optional.empty());
    when(commandJourneyRepository.save(any(CommandJourney.class))).thenReturn(savedJourney);

    assertThat(commandJourneyService.findOrCreateCommandJourneyForFeatures(List.of(feature1, feature2)))
        .isEqualTo(savedJourney);
    verify(featureJourneyStateService)
        .createInitialFeatureJourneyStates(savedJourney, List.of(feature1, feature2));
  }

  @Test
  void findOrCreateCommandJourneyForFeatures_whenNoFeatureHasAJourney_createsAndAssignsJourney() {
    var feature1 = FeatureTestUtil.newBuilder().build();
    var feature2 = FeatureTestUtil.newBuilder().build();
    var savedJourney = new CommandJourney();

    when(featureJourneyStateService.findJourneyForFeature(feature1)).thenReturn(Optional.empty());
    when(featureJourneyStateService.findJourneyForFeature(feature2)).thenReturn(Optional.empty());
    when(commandJourneyRepository.save(any(CommandJourney.class))).thenReturn(savedJourney);

    assertThat(commandJourneyService.findOrCreateCommandJourneyForFeatures(List.of(feature1, feature2)))
        .isEqualTo(savedJourney);
    verify(featureJourneyStateService)
        .createInitialFeatureJourneyStates(savedJourney, List.of(feature1, feature2));
  }

  @Test
  void getInitialFeatureIdsByCreatedFeatureId_whenFeatureSplit_mapsEachOutputToItsSourceOnly() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    var featureA = FeatureTestUtil.newBuilder().build();
    var untouchedFeature = FeatureTestUtil.newBuilder().build();
    var featureA1 = FeatureTestUtil.newBuilder().build();
    var featureA2 = FeatureTestUtil.newBuilder().build();
    var split = OperatorCommandTestUtil.newBuilder().build();
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getActiveCommands(journey)).thenReturn(List.of(split));
    when(featureJourneyStateService.getInputFeatureIdsByCreatedFeatureId(List.of(split))).thenReturn(Map.of(
        featureA1.getId(), Set.of(featureA.getId()),
        featureA2.getId(), Set.of(featureA.getId())
    ));
    when(featureJourneyStateService.getActiveFeatures(journey))
        .thenReturn(List.of(untouchedFeature, featureA1, featureA2));

    var result = commandJourneyService.getInitialFeatureIdsByCreatedFeatureId(journeyId);

    assertThat(result).isEqualTo(Map.of(
        featureA1.getId(), Set.of(featureA.getId()),
        featureA2.getId(), Set.of(featureA.getId())
    ));
  }

  @Test
  void getInitialFeatureIdsByCreatedFeatureId_whenSplitOutputsMerged_tracesThroughIntermediateFeatures() {
    var journeyId = UUID.randomUUID();
    var journey = new CommandJourney();
    var featureA = FeatureTestUtil.newBuilder().build();
    var featureB = FeatureTestUtil.newBuilder().build();
    var featureC = FeatureTestUtil.newBuilder().build();
    var featureA1 = FeatureTestUtil.newBuilder().build();
    var featureA2 = FeatureTestUtil.newBuilder().build();
    var featureA1B = FeatureTestUtil.newBuilder().build();
    var featureA2C = FeatureTestUtil.newBuilder().build();
    var commands = List.of(
        OperatorCommandTestUtil.newBuilder().build(),
        OperatorCommandTestUtil.newBuilder().build(),
        OperatorCommandTestUtil.newBuilder().build()
    );
    when(commandJourneyRepository.findById(journeyId)).thenReturn(Optional.of(journey));
    when(operatorCommandService.getActiveCommands(journey)).thenReturn(commands);
    when(featureJourneyStateService.getInputFeatureIdsByCreatedFeatureId(commands)).thenReturn(Map.of(
        featureA1.getId(), Set.of(featureA.getId()),
        featureA2.getId(), Set.of(featureA.getId()),
        featureA1B.getId(), Set.of(featureA1.getId(), featureB.getId()),
        featureA2C.getId(), Set.of(featureA2.getId(), featureC.getId())
    ));
    when(featureJourneyStateService.getActiveFeatures(journey)).thenReturn(List.of(featureA1B, featureA2C));

    var result = commandJourneyService.getInitialFeatureIdsByCreatedFeatureId(journeyId);

    assertThat(result).isEqualTo(Map.of(
        featureA1B.getId(), Set.of(featureA.getId(), featureB.getId()),
        featureA2C.getId(), Set.of(featureA.getId(), featureC.getId())
    ));
  }

  @Test
  void deleteAll() {
    commandJourneyService.deleteAll();

    verify(commandJourneyRepository).deleteAllInBulk();
  }
}
