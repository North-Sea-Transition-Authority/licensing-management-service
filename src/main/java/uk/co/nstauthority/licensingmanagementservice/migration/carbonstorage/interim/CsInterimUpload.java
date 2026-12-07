package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Both interim CS spreadsheet exports, read.
 */
record CsInterimUpload(List<CsChangeRow> changes, List<CsCase> cases) {

  /**
   * The Case Tracker's case for each change, by {@link CsChangeRow#changeKey()}. Where the Case Tracker holds a change
   * more than once, its first case is used.
   */
  Map<String, CsCase> caseByChangeKey() {
    var caseByChangeKey = new HashMap<String, CsCase>();
    cases.forEach(csCase -> caseByChangeKey.putIfAbsent(csCase.changeKey(), csCase));
    return caseByChangeKey;
  }

  /**
   * The Companies House number of every organisation the changes name, in any role, with the first name given to it.
   * Pending changes are never imported, so the organisations only they name are left out.
   */
  SortedMap<String, String> organisationNameByRegisteredNumber() {
    var caseByChangeKey = caseByChangeKey();

    return changes.stream()
        .filter(change -> change.pendingIn(caseByChangeKey.get(change.changeKey())).isEmpty())
        .flatMap(change -> Stream.of(change.licensees(), change.explorationOperators(), change.storageOperators()))
        .flatMap(List::stream)
        .collect(Collectors.toMap(
            CsParty::registeredNumber,
            CsParty::name,
            (firstName, laterName) -> firstName,
            TreeMap::new
        ));
  }
}
