package org.openmrs.module.mohbilling.db;

import org.openmrs.module.mohbilling.model.BillItemVerification;
import org.openmrs.module.mohbilling.model.BillVerification;
import org.openmrs.module.mohbilling.model.BillVerificationEvent;
import org.openmrs.module.mohbilling.model.BillVerificationReason;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Database access for the verification of global bills.  Voided rows are never returned.
 */
public interface BillVerificationDAO {

	/**
	 * @return the verification of each of the given bills that has started it, by global bill id
	 */
	Map<Integer, BillVerification> getBillVerifications(Collection<Integer> globalBillIds);

	BillVerification saveBillVerification(BillVerification verification);

	/**
	 * @return the latest decision on each item of the given bills that has one, by patient service bill id
	 */
	Map<Integer, BillItemVerification> getItems(Collection<Integer> globalBillIds);

	BillItemVerification saveItem(BillItemVerification item);

	/**
	 * @return the items of each of the given bills that are still billed (not voided, on a consommation that is not
	 * voided), by global bill id, in the order they were added; bills without such items are left out
	 */
	Map<Integer, List<Integer>> getActiveItemIds(Collection<Integer> globalBillIds);

	/**
	 * @return the insurance id and insurance category of each of the given bills, by global bill id
	 */
	Map<Integer, Object[]> getInsurances(Collection<Integer> globalBillIds);

	List<BillVerificationReason> getReasons(BillVerificationReason.Type type);

	BillVerificationReason getReason(Integer reasonId);

	/**
	 * @return the reason of the given type with the given name, ignoring case, or null if there is none
	 */
	BillVerificationReason getReasonByName(BillVerificationReason.Type type, String name);

	BillVerificationReason saveReason(BillVerificationReason reason);

	BillVerificationEvent saveEvent(BillVerificationEvent event);

	/**
	 * @return the audit trail of the bill, oldest first
	 */
	List<BillVerificationEvent> getEvents(Integer globalBillId);

	/**
	 * @return the number of events of each of the given bills that has any
	 */
	Map<Integer, Integer> getEventCounts(Collection<Integer> globalBillIds);
}
