package uk.co.fivium.gisframework.command;

import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
interface CommandJourneyRepository extends ListCrudRepository<CommandJourney, UUID> {

  /**
   * Deletes every command journey in a single statement.
   *
   * @deprecated This is intended for the GIS migration only.
   */
  @Deprecated(forRemoval = true)
  @Modifying
  @Query("DELETE FROM CommandJourney")
  void deleteAllInBulk();
}
