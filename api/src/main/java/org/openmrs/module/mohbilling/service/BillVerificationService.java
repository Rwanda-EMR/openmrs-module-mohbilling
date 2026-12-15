package org.openmrs.module.mohbilling.service;

import org.apache.commons.lang3.time.DateUtils;
import org.openmrs.annotation.Authorized;
import org.openmrs.api.OpenmrsService;
import org.openmrs.module.mohbilling.model.BillItemVerification;
import org.openmrs.module.mohbilling.model.BillVerificationBulkResult;
import org.openmrs.module.mohbilling.model.BillVerificationEvent;
import org.openmrs.module.mohbilling.model.BillVerificationReason;
import org.openmrs.module.mohbilling.model.BillVerificationScope;
import org.openmrs.module.mohbilling.model.BillVerificationStage;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Verifies the items of global bills, in four steps:
 * <ol>
 *     <li>the facility accepts or rejects each item, then sends the bill to the insurer</li>
 *     <li>the insurer accepts or rejects each item the facility accepted</li>
 *     <li>the facility accepts each rejection of the insurer, or disputes it</li>
 *     <li>after discussing each disputed item with the facility, the insurer accepts or rejects it for good</li>
 * </ol>
 * A step is over when whoever acts at it submits their decisions; the bill skips the steps it does not need.  Each
 * rejection and each dispute needs a reason, chosen from the reasons given before or typed as a new one.  A bill that
 * gets an item still to decide after the facility review (an item added or un-voided later) goes back to the facility
 * review.
 */
public interface BillVerificationService extends OpenmrsService {

	String PRIVILEGE_FACILITY = "Billing RHIP Verification - Facility";

	String PRIVILEGE_INSURER = "Billing RHIP Verification - Insurer";

	/**
	 * The user property with the insurance an insurer's verifier works for.  A verifier only sees and verifies the
	 * bills of that insurance.
	 */
	String USER_PROPERTY_INSURANCE_ID = "mohbilling.verifierInsuranceId";

	/**
	 * The global property with the insurances whose bills are verified: insurance ids and categories such as
	 * "category:MUTUELLE".  Only the MUTUELLE insurances when blank.
	 */
	String GLOBAL_PROPERTY_INSURANCES = "mohbilling.billVerification.insurances";

	/**
	 * @return the step the bill is at
	 */
	@Transactional(readOnly = true)
	BillVerificationStage getStage(Integer globalBillId);

	/**
	 * @return the step each of the given bills is at, by global bill id
	 */
	@Transactional(readOnly = true)
	Map<Integer, BillVerificationStage> getStages(Collection<Integer> globalBillIds);

	/**
	 * @return the latest decision on each item of the given bills that has one, by patient service bill id.  Items
	 * missing from the result are pending.
	 */
	@Transactional(readOnly = true)
	Map<Integer, BillItemVerification> getItems(Collection<Integer> globalBillIds);

	/**
	 * @return the number of entries in the audit trail of each of the given bills that has any
	 */
	@Transactional(readOnly = true)
	Map<Integer, Integer> getEventCounts(Collection<Integer> globalBillIds);

	/**
	 * @return the audit trail of the bill, oldest first
	 */
	@Transactional(readOnly = true)
	List<BillVerificationEvent> getEvents(Integer globalBillId);

	/**
	 * @return the reasons of the given type given before, to choose from
	 */
	@Transactional(readOnly = true)
	List<BillVerificationReason> getReasons(BillVerificationReason.Type type);

	/**
	 * @return the insurances the current user verifies bills for, from the {@link #USER_PROPERTY_INSURANCE_ID} user
	 * property: one insurance id, or several separated by commas.  Empty if the user is not limited to some insurances.
	 * A value that isn't an insurance id is ignored, and a property with no valid id limits the user to no insurance,
	 * so a mistake hides bills rather than showing all of them.
	 */
	List<Integer> getVerifierInsuranceIds();

	/**
	 * @return true if the current user only sees the bills of some insurances: they are linked to insurances, or they
	 * are an insurer's verifier, who must be
	 */
	boolean isLimitedToInsurances();

	/**
	 * @return true if the current user is an insurer's verifier and nothing more, so must only see the bills of the
	 * insurance they work for
	 */
	boolean isInsurerOnly();

	/**
	 * @return true if the current user can see the bills of the given insurance: a verifier linked to an insurance
	 * only sees the bills of that insurance, and an insurer's verifier linked to none sees no bills
	 */
	boolean canSeeBillsOf(Integer insuranceId);

	/**
	 * @return the insurances whose bills are verified
	 */
	BillVerificationScope getScope();

	/**
	 * @return true if the bills of the insurance with the given id and category are verified
	 */
	boolean appliesTo(Integer insuranceId, String insuranceCategory);

	/**
	 * @return true if the bill is of an insurance whose bills are verified
	 */
	@Transactional(readOnly = true)
	boolean appliesToBill(Integer globalBillId);

	/**
	 * @return those of the given bills that are of an insurance whose bills are verified
	 */
	@Transactional(readOnly = true)
	List<Integer> getVerifiedBills(Collection<Integer> globalBillIds);

	/**
	 * @return true if the current user can act on the items of the bill now
	 */
	@Transactional(readOnly = true)
	boolean canAct(Integer globalBillId);

	/**
	 * @return true if the current user can act on the items of a bill of the given insurance at the given step
	 */
	boolean canActAt(BillVerificationStage stage, Integer insuranceId);

	/**
	 * Accepts or rejects an item at the step its bill is at.  When the facility responds to the insurer, accepting means
	 * accepting the rejection of the insurer, and rejecting means disputing it.  A decision can be changed until the
	 * step is submitted.
	 * @param reasonId the reason chosen, for a rejection or a dispute
	 * @param otherReason a reason typed instead of choosing one; it is saved, and offered from then on
	 * @param note anything else to say about the decision
	 * @return the decision
	 */
	@Transactional
	@Authorized(value = { PRIVILEGE_FACILITY, PRIVILEGE_INSURER }, requireAll = false)
	BillItemVerification decide(Integer globalBillId, Integer patientServiceBillId, boolean accept, Integer reasonId,
	                            String otherReason, String note);

	/**
	 * Accepts or rejects, with the same reason, every item that still needs a decision at the step the bill is at.
	 * Items already decided at this step keep their decision.
	 * @return the number of items decided
	 */
	@Transactional
	@Authorized(value = { PRIVILEGE_FACILITY, PRIVILEGE_INSURER }, requireAll = false)
	int decideAll(Integer globalBillId, boolean accept, Integer reasonId, String otherReason, String note);

	/**
	 * Ends the step the bill is at, once every item to decide at it has a decision, and moves the bill to the next
	 * step it needs
	 * @return the step the bill moved to
	 */
	@Transactional
	@Authorized(value = { PRIVILEGE_FACILITY, PRIVILEGE_INSURER }, requireAll = false)
	BillVerificationStage submit(Integer globalBillId);

	/**
	 * @return how many of the given bills at the facility review are ready to send to the insurer, and how many are not
	 */
	@Transactional(readOnly = true)
	BillVerificationBulkResult getBulkSendSummary(Collection<Integer> globalBillIds);

	/**
	 * Sends to the insurer every one of the given bills that is at the facility review and whose every item the
	 * facility has decided.  The other bills stay where they are.
	 * @return how many bills were sent, closed, or left at the facility review
	 */
	@Transactional
	@Authorized(PRIVILEGE_FACILITY)
	BillVerificationBulkResult sendAllToInsurer(Collection<Integer> globalBillIds);

	/**
	 * @return how many of the given bills waiting for the insurer, at the insurer review or the final decision, have
	 * every item decided, so the insurer can submit them together
	 */
	@Transactional(readOnly = true)
	BillVerificationBulkResult getInsurerBulkSummary(Collection<Integer> globalBillIds);

	/**
	 * Submits the review of every one of the given bills that is waiting for the insurer, at the insurer review or the
	 * final decision, and whose every item the insurer has decided.  A bill with rejected items goes back to the
	 * facility, the others are closed.  The other bills stay where they are.
	 * @return how many bills went back to the facility, were closed, or still have items to decide
	 */
	@Transactional
	@Authorized(PRIVILEGE_INSURER)
	BillVerificationBulkResult submitAllInsurerReviews(Collection<Integer> globalBillIds);

	/**
	 * @return the start of the day of the given date, or null.  A bill covers whole days: what happened before the
	 * admission was opened that day, like registration, vitals and consultation, is part of the patient's journey.
	 */
	static Date startOfDay(Date date) {
		return date == null ? null : DateUtils.truncate(date, Calendar.DATE);
	}

	/**
	 * @return the last millisecond of the day of the given date, or null
	 */
	static Date endOfDay(Date date) {
		return date == null ? null : new Date(DateUtils.ceiling(date, Calendar.DATE).getTime() - 1);
	}
}
