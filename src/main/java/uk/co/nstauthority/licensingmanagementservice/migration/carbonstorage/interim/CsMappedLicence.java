package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.time.LocalDate;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;

/**
 * Everything the import writes for one licence.
 *
 * @param positions   in the order they happened
 * @param licenseeIds the licensees the licence holds after its last position, which become its current licensees
 */
record CsMappedLicence(
    String licenceReference,
    List<CsMappedPosition> positions,
    LicenceStatusType status,
    LocalDate statusDate,
    List<Integer> licenseeIds
) {

  String licenceNumber() {
    return licenceReference.substring(CsLicenceMapper.CARBON_STORAGE_PREFIX.length());
  }
}
