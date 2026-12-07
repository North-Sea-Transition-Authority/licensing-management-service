package uk.co.fivium.gisframework.command;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OperatorCommandRepository extends ListCrudRepository<OperatorCommand, UUID> {

  @Query("SELECT MAX(command.commandOrder) FROM OperatorCommand command WHERE command.commandJourney = :commandJourney")
  Optional<Integer> findMaxCommandOrderByCommandJourney(CommandJourney commandJourney);

  Optional<OperatorCommand> findFirstByCommandJourneyAndStatusOrderByCommandOrderDesc(CommandJourney commandJourney,
                                                                                      CommandStatus status);

  Optional<OperatorCommand> findFirstByCommandJourneyAndStatusOrderByCommandOrderAsc(CommandJourney commandJourney,
                                                                                     CommandStatus status);

  List<OperatorCommand> findAllByCommandJourneyAndStatus(CommandJourney commandJourney, CommandStatus status);

  List<OperatorCommand> findAllByCommandJourney(CommandJourney commandJourney);

  List<OperatorCommand> findAllByCommandJourneyAndStatusOrderByCommandOrderAsc(CommandJourney commandJourney,
                                                                               CommandStatus status);

  /**
   * Deletes every operator command in a single statement.
   *
   * @deprecated This is intended for the GIS migration only.
   */
  @Deprecated(forRemoval = true)
  @Modifying
  @Query("DELETE FROM OperatorCommand")
  void deleteAllInBulk();
}
