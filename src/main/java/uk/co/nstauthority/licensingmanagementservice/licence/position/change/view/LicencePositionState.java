package uk.co.nstauthority.licensingmanagementservice.licence.position.change.view;

import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.withoutTrailingZeros;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;

/**
 * Everything a licence holds at a position, built up by applying its operations in order.
 *
 * @param blockFeatureIdToSubareas the blocks the licence holds and the subareas dividing up each of them. Only block
 *                                 operations change which blocks are held; subarea operations only change the subareas
 *                                 on a held block.
 * @param blockFeatureIdToSubareaEquity the beneficial interests held in each subarea, by organisation. Ending a block
 *                                      or subarea drops its beneficial interests, except those of subareas relinquished
 *                                      from the block, which are dropped when the subarea is ended.
 * @param blockFeatureIdToRelinquishedSubareas the subareas that have been relinquished but not ended on a block.
 */
public record LicencePositionState(
    @Nullable Integer administratorId,
    @Nullable Integer storageOperatorId,
    @Nullable Integer explorationOperatorId,
    Set<Integer> licenseeIds,
    Map<Integer, BigDecimal> equityByOrganisationId,
    Map<UUID, Set<SubareaDetails>> blockFeatureIdToSubareas,
    Map<UUID, Map<SubareaDetails, Map<Integer, BigDecimal>>> blockFeatureIdToSubareaEquity,
    Map<UUID, Set<SubareaDetails>> blockFeatureIdToRelinquishedSubareas
) {

  public static final LicencePositionState EMPTY =
      new LicencePositionState(null, null, null, Set.of(), Map.of(), Map.of(), Map.of(), Map.of());

  public Set<Integer> legalEntityOrganisationUnitIds() {
    return Stream.of(
        Stream.of(administratorId),
        Stream.of(storageOperatorId),
        Stream.of(explorationOperatorId),
        licenseeIds.stream(),
        beneficialInterestHolderIds().stream()
    )
        .flatMap(Function.identity())
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  /**
   * The same state with every collection in it read only, for a state shared beyond the request that resolved it.
   */
  public LicencePositionState asReadOnly() {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        Collections.unmodifiableSet(licenseeIds),
        Collections.unmodifiableMap(equityByOrganisationId),
        withReadOnlyValues(blockFeatureIdToSubareas, Collections::unmodifiableSet),
        withReadOnlyValues(
            blockFeatureIdToSubareaEquity,
            subareaEquity -> withReadOnlyValues(subareaEquity, Collections::unmodifiableMap)
        ),
        withReadOnlyValues(blockFeatureIdToRelinquishedSubareas, Collections::unmodifiableSet)
    );
  }

  private static <K, V> Map<K, V> withReadOnlyValues(Map<K, V> map, UnaryOperator<V> readOnlyValue) {
    var copy = new LinkedHashMap<K, V>();
    map.forEach((key, value) -> copy.put(key, readOnlyValue.apply(value)));
    return Collections.unmodifiableMap(copy);
  }

  public LicencePositionState withAdministratorId(Integer administratorId) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  public LicencePositionState withStorageOperatorId(Integer storageOperatorId) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  public LicencePositionState withExplorationOperatorId(Integer explorationOperatorId) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  public LicencePositionState withEquityByOrganisationId(Map<Integer, BigDecimal> equityByOrganisationId) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  public LicencePositionState withLicenseeIds(Collection<Integer> licenseesToAdd, Collection<Integer> licenseesToRemove) {
    var newLicenseeIds = new HashSet<>(licenseeIds);
    newLicenseeIds.addAll(licenseesToAdd);
    newLicenseeIds.removeAll(licenseesToRemove);
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        newLicenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  /**
   * Returns the id of the organisation that fills the role identified by the operation type.
   *
   * @param operationType one of {@link AdministratorOperation}, {@link StorageOperatorOperation}
   *                       or {@link ExplorationOperatorOperation}
   * @return the {@code administratorId}, {@code storageOperatorId} or {@code  explorationOperatorId} respectively,
   *         or {@code null} if no organisation is set for that role
   * @throws IllegalArgumentException if the operation type is not one of the supported types
   */
  @Nullable
  public Integer getOrganisationIdFor(Class<? extends LicenceOperation> operationType) {
    return switch (operationType) {
      case Class<?> c when c.equals(AdministratorOperation.class) -> administratorId;
      case Class<?> c when c.equals(StorageOperatorOperation.class) -> storageOperatorId;
      case Class<?> c when c.equals(ExplorationOperatorOperation.class) -> explorationOperatorId;
      default -> throw new IllegalArgumentException(
          "Unsupported operation type for retrieving organisation id: " + operationType);
    };
  }

  public Set<UUID> blockFeatureIds() {
    return Set.copyOf(blockFeatureIdToSubareas.keySet());
  }

  public List<SubareaDetails> subareasOf(UUID blockFeatureId) {
    return List.copyOf(blockFeatureIdToSubareas.getOrDefault(blockFeatureId, Set.of()));
  }

  public Map<Integer, BigDecimal> subareaEquityOf(
      UUID blockFeatureId,
      SubareaDetails subarea
  ) {
    return blockFeatureIdToSubareaEquity.getOrDefault(blockFeatureId, Map.of()).getOrDefault(subarea, Map.of());
  }

  public boolean hasFeatures(Collection<UUID> blockFeatureIds, Collection<SubareaDetails> subareas) {
    if (!blockFeatureIdToSubareas.keySet().containsAll(blockFeatureIds)) {
      return false;
    }

    var subareasOnBlocks = blockFeatureIds.stream()
        .flatMap(blockFeatureId -> blockFeatureIdToSubareas.get(blockFeatureId).stream())
        .collect(Collectors.toSet());
    return subareasOnBlocks.containsAll(subareas);
  }

  public Set<Integer> beneficialInterestHolderIds() {
    return Stream.concat(
        equityByOrganisationId.keySet().stream(),
        blockFeatureIdToSubareaEquity.values().stream()
            .flatMap(subareaEquity -> subareaEquity.values().stream())
            .flatMap(subareaEquityByOrganisationId -> subareaEquityByOrganisationId.keySet().stream())
    ).collect(Collectors.toSet());
  }

  /**
   * Holds the block, adding the subareas to any it is already divided into.
   */
  public LicencePositionState withBlock(
      UUID blockFeatureId,
      Collection<SubareaDetails> subareas
  ) {
    var blockSubareas = new LinkedHashSet<>(blockFeatureIdToSubareas.getOrDefault(blockFeatureId, Set.of()));
    blockSubareas.addAll(subareas);
    return withBlockSubareas(blockFeatureId, blockSubareas);
  }

  public LicencePositionState withoutBlocks(Collection<UUID> blockFeatureIds) {
    var updatedBlockFeatureIdToSubareas = new HashMap<>(blockFeatureIdToSubareas);
    updatedBlockFeatureIdToSubareas.keySet().removeAll(blockFeatureIds);
    var updatedBlockFeatureIdToSubareaEquity = new HashMap<>(blockFeatureIdToSubareaEquity);
    for (var blockFeatureId : blockFeatureIds) {
      var relinquishedSubareaEquity = new HashMap<>(
          updatedBlockFeatureIdToSubareaEquity.getOrDefault(blockFeatureId, Map.of())
      );
      relinquishedSubareaEquity.keySet().retainAll(
          blockFeatureIdToRelinquishedSubareas.getOrDefault(blockFeatureId, Set.of())
      );
      if (relinquishedSubareaEquity.isEmpty()) {
        updatedBlockFeatureIdToSubareaEquity.remove(blockFeatureId);
      } else {
        updatedBlockFeatureIdToSubareaEquity.put(blockFeatureId, relinquishedSubareaEquity);
      }
    }

    return withBlockFeatureIdToSubareas(updatedBlockFeatureIdToSubareas)
        .withBlockFeatureIdToSubareaEquity(updatedBlockFeatureIdToSubareaEquity);
  }

  /**
   * Removes the blocks along with every subarea on them, relinquished or not, and their beneficial interests.
   */
  public LicencePositionState withoutBlocksAndSubareas(Collection<UUID> blockFeatureIds) {
    var updatedBlockFeatureIdToSubareas = new HashMap<>(blockFeatureIdToSubareas);
    updatedBlockFeatureIdToSubareas.keySet().removeAll(blockFeatureIds);
    var updatedBlockFeatureIdToSubareaEquity = new HashMap<>(blockFeatureIdToSubareaEquity);
    updatedBlockFeatureIdToSubareaEquity.keySet().removeAll(blockFeatureIds);
    var updatedBlockFeatureIdToRelinquishedSubareas = new HashMap<>(blockFeatureIdToRelinquishedSubareas);
    updatedBlockFeatureIdToRelinquishedSubareas.keySet().removeAll(blockFeatureIds);

    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        Collections.unmodifiableMap(updatedBlockFeatureIdToSubareas),
        Collections.unmodifiableMap(updatedBlockFeatureIdToSubareaEquity),
        Collections.unmodifiableMap(updatedBlockFeatureIdToRelinquishedSubareas)
    );
  }

  public LicencePositionState withSubareaEquity(
      UUID blockFeatureId,
      SubareaDetails subareaDetails,
      Integer organisationId,
      BigDecimal equity
  ) {
    var subareaEquityForBlock = new HashMap<>(blockFeatureIdToSubareaEquity.getOrDefault(blockFeatureId, Map.of()));
    var subareaEquityByOrganisationId = new HashMap<>(subareaEquityForBlock.getOrDefault(subareaDetails, Map.of()));

    subareaEquityForBlock.put(subareaDetails, subareaEquityByOrganisationId);
    subareaEquityByOrganisationId.put(organisationId, withoutTrailingZeros(equity));

    return withBlockSubareaEquity(blockFeatureId, subareaEquityForBlock);
  }

  public LicencePositionState withSubareaEquity(
      UUID blockFeatureId,
      SubareaDetails subareaDetails,
      Map<Integer, BigDecimal> equityByOrganisationId
  ) {
    if (equityByOrganisationId.isEmpty()) {
      return this;
    }

    var subareaEquityForBlock = new HashMap<>(blockFeatureIdToSubareaEquity.getOrDefault(blockFeatureId, Map.of()));
    subareaEquityForBlock.put(subareaDetails, equityByOrganisationId);

    return withBlockSubareaEquity(blockFeatureId, subareaEquityForBlock);
  }

  /**
   * Adds the subareas to the block, leaving the state as it was when the block is not held.
   */
  public LicencePositionState withSubareas(
      UUID blockFeatureId,
      Collection<SubareaDetails> subareas
  ) {
    var currentSubareas = blockFeatureIdToSubareas.get(blockFeatureId);
    if (currentSubareas == null) {
      return this;
    }

    var blockSubareas = new LinkedHashSet<>(currentSubareas);
    blockSubareas.addAll(subareas);
    return withBlockSubareas(blockFeatureId, blockSubareas);
  }

  /**
   * Removes the subareas and their beneficial interests from the block, leaving the state as it was when the block is
   * not held.
   */
  public LicencePositionState withoutSubareas(
      UUID blockFeatureId,
      Collection<SubareaDetails> subareas
  ) {
    var currentSubareas = blockFeatureIdToSubareas.get(blockFeatureId);
    if (currentSubareas == null) {
      return this;
    }

    var blockSubareas = new LinkedHashSet<>(currentSubareas);
    blockSubareas.removeAll(subareas);
    return withBlockSubareas(blockFeatureId, blockSubareas)
        .withoutSubareaEquity(blockFeatureId, subareas);
  }

  public List<SubareaDetails> relinquishedSubareasOf(UUID blockFeatureId) {
    return List.copyOf(blockFeatureIdToRelinquishedSubareas.getOrDefault(blockFeatureId, Set.of()));
  }

  public boolean hasSubareaOnBlock(
      UUID blockFeatureId,
      SubareaDetails subarea
  ) {
    return blockFeatureIdToSubareas.getOrDefault(blockFeatureId, Set.of()).contains(subarea)
        || blockFeatureIdToRelinquishedSubareas.getOrDefault(blockFeatureId, Set.of()).contains(subarea);
  }

  public boolean hasSubarea(SubareaDetails subarea) {
    return Stream.concat(blockFeatureIdToSubareas.values().stream(), blockFeatureIdToRelinquishedSubareas.values().stream())
        .anyMatch(subareas -> subareas.contains(subarea));
  }

  public LicencePositionState withRelinquishedSubareas(
      UUID blockFeatureId,
      Collection<SubareaDetails> subareas
  ) {
    if (subareas.isEmpty()) {
      return this;
    }

    var relinquishedSubareas = new LinkedHashSet<>(
        blockFeatureIdToRelinquishedSubareas.getOrDefault(blockFeatureId, Set.of())
    );
    relinquishedSubareas.addAll(subareas);
    return withBlockRelinquishedSubareas(blockFeatureId, relinquishedSubareas);
  }

  public LicencePositionState withoutRelinquishedSubarea(
      UUID blockFeatureId,
      SubareaDetails subarea
  ) {
    var currentRelinquishedSubareas = blockFeatureIdToRelinquishedSubareas.get(blockFeatureId);
    if (currentRelinquishedSubareas == null) {
      return this;
    }

    var relinquishedSubareas = new LinkedHashSet<>(currentRelinquishedSubareas);
    relinquishedSubareas.remove(subarea);
    return withBlockRelinquishedSubareas(blockFeatureId, relinquishedSubareas)
        .withoutSubareaEquity(blockFeatureId, Set.of(subarea));
  }

  private LicencePositionState withBlockRelinquishedSubareas(
      UUID blockFeatureId,
      Set<SubareaDetails> relinquishedSubareas
  ) {
    var updatedBlockFeatureIdToRelinquishedSubareas = new HashMap<>(blockFeatureIdToRelinquishedSubareas);
    if (relinquishedSubareas.isEmpty()) {
      updatedBlockFeatureIdToRelinquishedSubareas.remove(blockFeatureId);
    } else {
      updatedBlockFeatureIdToRelinquishedSubareas.put(blockFeatureId, Collections.unmodifiableSet(relinquishedSubareas));
    }
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        blockFeatureIdToSubareaEquity,
        Collections.unmodifiableMap(updatedBlockFeatureIdToRelinquishedSubareas)
    );
  }

  private LicencePositionState withBlockSubareas(
      UUID blockFeatureId,
      Set<SubareaDetails> blockSubareas
  ) {
    var updatedBlockFeatureIdToSubareas = new HashMap<>(blockFeatureIdToSubareas);
    updatedBlockFeatureIdToSubareas.put(blockFeatureId, Collections.unmodifiableSet(blockSubareas));
    return withBlockFeatureIdToSubareas(updatedBlockFeatureIdToSubareas);
  }

  private LicencePositionState withBlockFeatureIdToSubareas(Map<UUID, Set<SubareaDetails>> blockFeatureIdToSubareas) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        Collections.unmodifiableMap(blockFeatureIdToSubareas),
        blockFeatureIdToSubareaEquity,
        blockFeatureIdToRelinquishedSubareas
    );
  }

  private LicencePositionState withoutSubareaEquity(
      UUID blockFeatureId,
      Collection<SubareaDetails> subareas
  ) {
    var subareaEquityForBlock = new HashMap<>(blockFeatureIdToSubareaEquity.getOrDefault(blockFeatureId, Map.of()));
    subareaEquityForBlock.keySet().removeAll(subareas);
    return withBlockSubareaEquity(blockFeatureId, subareaEquityForBlock);
  }

  private LicencePositionState withBlockSubareaEquity(
      UUID blockFeatureId,
      Map<SubareaDetails, Map<Integer, BigDecimal>> subareaEquityForBlock
  ) {
    var updatedBlockFeatureIdToSubareaEquity = new HashMap<>(blockFeatureIdToSubareaEquity);
    if (subareaEquityForBlock.isEmpty()) {
      updatedBlockFeatureIdToSubareaEquity.remove(blockFeatureId);
    } else {
      updatedBlockFeatureIdToSubareaEquity.put(blockFeatureId, subareaEquityForBlock);
    }
    return withBlockFeatureIdToSubareaEquity(updatedBlockFeatureIdToSubareaEquity);
  }

  private LicencePositionState withBlockFeatureIdToSubareaEquity(
      Map<UUID, Map<SubareaDetails, Map<Integer, BigDecimal>>> blockFeatureIdToSubareaEquity
  ) {
    return new LicencePositionState(
        administratorId,
        storageOperatorId,
        explorationOperatorId,
        licenseeIds,
        equityByOrganisationId,
        blockFeatureIdToSubareas,
        Collections.unmodifiableMap(blockFeatureIdToSubareaEquity),
        blockFeatureIdToRelinquishedSubareas
    );
  }
}
