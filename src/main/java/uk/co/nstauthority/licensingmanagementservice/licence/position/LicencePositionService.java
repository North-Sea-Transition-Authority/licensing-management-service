package uk.co.nstauthority.licensingmanagementservice.licence.position;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;

@Service
public class LicencePositionService {

  private final LicencePositionRepository licencePositionRepository;

  public LicencePositionService(LicencePositionRepository licencePositionRepository) {
    this.licencePositionRepository = licencePositionRepository;
  }

  @Transactional
  public LicencePosition createLicencePosition(
      Licence licence,
      LicenceTransaction transaction,
      LocalDate positionDate
  ) {
    //TODO LMS2-63: Add a lock to licence to serialise concurrent position inserts
    var maxOrder = licencePositionRepository.findMaxPositionDateOrder(licence, positionDate);
    var positionDateOrder = (maxOrder == null) ? 1 : maxOrder + 1;

    LicencePosition licencePosition = new LicencePosition();
    licencePosition.setLicence(licence);
    licencePosition.setLicenceTransaction(transaction);
    licencePosition.setPositionDate(positionDate);
    licencePosition.setPositionDateOrder(positionDateOrder);
    licencePosition.setStatus(LicencePositionStatus.EXECUTED);

    return licencePositionRepository.save(licencePosition);
  }

  public Optional<LicencePosition> findById(UUID licencePositionId) {
    return licencePositionRepository.findById(licencePositionId);
  }

  public List<LicencePosition> findByLicence(Licence licence) {
    return licencePositionRepository.findByLicence(licence);
  }

  public LicencePosition getPositionForLicence(Licence licence, UUID licencePositionId) {
    return licencePositionRepository.findByIdAndLicence(licencePositionId, licence)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "licencePosition", licencePositionId));
  }

  public List<LicencePosition> findByLicenceTransaction(LicenceTransaction licenceTransaction) {
    return licencePositionRepository.findByLicenceTransaction(licenceTransaction);
  }

  public List<LicencePosition> getExecutedChronologicalLicencePositions(Licence licence) {
    return getExecutedChronologicalLicencePositions(Collections.singletonList(licence));
  }

  /**
   * A list of licence positions for all the given licences.
   *
   * @param licences the licences to get positions for
   * @return list of positions, sorted by position date and position date order
   */
  public List<LicencePosition> getExecutedChronologicalLicencePositions(Collection<Licence> licences) {
    return licencePositionRepository.findByLicenceInAndStatusOrderByPositionDateAscPositionDateOrderAsc(
        licences,
        LicencePositionStatus.EXECUTED
    );
  }

  /**
   * The executed positions of every licence, sorted by position date and position date order.
   */
  public List<LicencePosition> getAllExecutedChronologicalLicencePositions() {
    return licencePositionRepository.findByStatusOrderByPositionDateAscPositionDateOrderAsc(
        LicencePositionStatus.EXECUTED
    );
  }
}
