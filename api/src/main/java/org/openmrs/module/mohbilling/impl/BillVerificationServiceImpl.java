package org.openmrs.module.mohbilling.impl;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.User;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.APIException;
import org.openmrs.api.context.Context;
import org.openmrs.api.impl.BaseOpenmrsService;
import org.openmrs.module.mohbilling.db.BillVerificationDAO;
import org.openmrs.module.mohbilling.model.BillItemVerification;
import org.openmrs.module.mohbilling.model.BillItemVerificationStatus;
import org.openmrs.module.mohbilling.model.BillVerification;
import org.openmrs.module.mohbilling.model.BillVerificationBulkResult;
import org.openmrs.module.mohbilling.model.BillVerificationEvent;
import org.openmrs.module.mohbilling.model.BillVerificationReason;
import org.openmrs.module.mohbilling.model.BillVerificationScope;
import org.openmrs.module.mohbilling.model.BillVerificationStage;
import org.openmrs.module.mohbilling.service.BillVerificationService;
import org.openmrs.util.PrivilegeConstants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BillVerificationServiceImpl extends BaseOpenmrsService implements BillVerificationService {

	static final int MAX_REASON_LENGTH = 255;

	static final int MAX_NOTE_LENGTH = 1000;

	private final Log log = LogFactory.getLog(getClass());

	private BillVerificationDAO dao;

	public void setDao(BillVerificationDAO dao) {
		this.dao = dao;
	}

	@Override
	public BillVerificationStage getStage(Integer globalBillId) {
		return getStages(Collections.singletonList(globalBillId)).get(globalBillId);
	}

	/**
	 * A bill past the facility review that has an item still to decide (added or un-voided since) is back at the
	 * facility review, so that item is verified before the bill can close.
	 */
	@Override
	public Map<Integer, BillVerificationStage> getStages(Collection<Integer> globalBillIds) {
		Map<Integer, BillVerificationStage> ret = new HashMap<Integer, BillVerificationStage>();
		Map<Integer, BillVerification> saved = dao.getBillVerifications(globalBillIds);
		List<Integer> pastFacilityReview = new ArrayList<Integer>();
		for (Integer globalBillId : globalBillIds) {
			BillVerification verification = saved.get(globalBillId);
			BillVerificationStage stage = verification == null ? BillVerificationStage.FACILITY_REVIEW : verification.getStage();
			ret.put(globalBillId, stage);
			if (stage != BillVerificationStage.FACILITY_REVIEW) {
				pastFacilityReview.add(globalBillId);
			}
		}
		if (!pastFacilityReview.isEmpty()) {
			Map<Integer, BillItemVerification> items = dao.getItems(pastFacilityReview);
			for (Map.Entry<Integer, List<Integer>> entry : dao.getActiveItemIds(pastFacilityReview).entrySet()) {
				for (Integer itemId : entry.getValue()) {
					if (getStatus(items, itemId) == BillItemVerificationStatus.PENDING) {
						ret.put(entry.getKey(), BillVerificationStage.FACILITY_REVIEW);
						break;
					}
				}
			}
		}
		return ret;
	}

	@Override
	public Map<Integer, BillItemVerification> getItems(Collection<Integer> globalBillIds) {
		return dao.getItems(globalBillIds);
	}

	@Override
	public Map<Integer, Integer> getEventCounts(Collection<Integer> globalBillIds) {
		return dao.getEventCounts(globalBillIds);
	}

	@Override
	public List<BillVerificationEvent> getEvents(Integer globalBillId) {
		return dao.getEvents(globalBillId);
	}

	@Override
	public List<BillVerificationReason> getReasons(BillVerificationReason.Type type) {
		return dao.getReasons(type);
	}

	/**
	 * @return the insurances the current user verifies bills for, from the {@link #USER_PROPERTY_INSURANCE_ID} user
	 * property: one insurance id, or several separated by commas.  Empty if the user is not limited to some insurances.
	 * A value that isn't an insurance id is ignored, and a property with no valid id limits the user to no insurance,
	 * so a mistake hides bills rather than showing all of them.
	 */
	@Override
	public List<Integer> getVerifierInsuranceIds() {
		User user = getAuthenticatedUser();
		String value = user == null ? null : user.getUserProperty(USER_PROPERTY_INSURANCE_ID);
		if (StringUtils.isBlank(value)) {
			return Collections.emptyList();
		}
		List<Integer> ret = new ArrayList<Integer>();
		for (String part : value.split("[,;\\s]+")) {
			if (StringUtils.isBlank(part)) {
				continue;
			}
			try {
				Integer insuranceId = Integer.valueOf(part.trim());
				if (!ret.contains(insuranceId)) {
					ret.add(insuranceId);
				}
			}
			catch (NumberFormatException e) {
				log.warn("User property " + USER_PROPERTY_INSURANCE_ID + " of " + user.getUsername()
						+ " has a value that is not an insurance id, which is ignored: " + part);
			}
		}
		if (ret.isEmpty()) {
			ret.add(-1);
		}
		return ret;
	}

	/**
	 * @return true if the current user only sees the bills of some insurances: they are linked to insurances, or they
	 * are an insurer's verifier, who must be
	 */
	@Override
	public boolean isLimitedToInsurances() {
		return !getVerifierInsuranceIds().isEmpty() || isInsurerOnly();
	}

	/**
	 * @return true if the current user is an insurer's verifier and nothing more, so must only see the bills of the
	 * insurance they work for
	 */
	@Override
	public boolean isInsurerOnly() {
		return hasPrivilege(PRIVILEGE_INSURER) && !hasPrivilege(PRIVILEGE_FACILITY);
	}

	/**
	 * @return true if the current user can see the bills of the given insurance: a verifier linked to an insurance
	 * only sees the bills of that insurance, and an insurer's verifier linked to none sees no bills
	 */
	@Override
	public boolean canSeeBillsOf(Integer insuranceId) {
		List<Integer> verifierInsuranceIds = getVerifierInsuranceIds();
		if (!verifierInsuranceIds.isEmpty()) {
			return verifierInsuranceIds.contains(insuranceId);
		}
		return !isInsurerOnly();
	}

	@Override
	public BillVerificationScope getScope() {
		return new BillVerificationScope(getScopeSetting());
	}

	@Override
	public boolean appliesTo(Integer insuranceId, String insuranceCategory) {
		return getScope().includes(insuranceId, insuranceCategory);
	}

	@Override
	public boolean appliesToBill(Integer globalBillId) {
		return globalBillId != null && getVerifiedBills(Collections.singletonList(globalBillId)).contains(globalBillId);
	}

	@Override
	public List<Integer> getVerifiedBills(Collection<Integer> globalBillIds) {
		List<Integer> ret = new ArrayList<Integer>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		BillVerificationScope scope = getScope();
		for (Map.Entry<Integer, Object[]> entry : dao.getInsurances(globalBillIds).entrySet()) {
			if (scope.includes((Integer) entry.getValue()[0], (String) entry.getValue()[1])) {
				ret.add(entry.getKey());
			}
		}
		Collections.sort(ret);
		return ret;
	}

	@Override
	public boolean canAct(Integer globalBillId) {
		return canActAt(getStage(globalBillId), getInsuranceId(globalBillId));
	}

	@Override
	public boolean canActAt(BillVerificationStage stage, Integer insuranceId) {
		if (stage.getActor() == BillVerificationStage.Actor.FACILITY) {
			return hasPrivilege(PRIVILEGE_FACILITY);
		}
		if (stage.getActor() == BillVerificationStage.Actor.INSURER) {
			return hasPrivilege(PRIVILEGE_INSURER) && canSeeBillsOf(insuranceId);
		}
		return false;
	}

	@Override
	public BillItemVerification decide(Integer globalBillId, Integer patientServiceBillId, boolean accept, Integer reasonId,
	                                   String otherReason, String note) {
		BillVerificationStage stage = getStageToActAt(globalBillId);
		checkCanAct(globalBillId, stage);
		if (!getActiveItemIds(globalBillId).contains(patientServiceBillId)) {
			throw new APIException("The item is not on this bill, or it was voided.");
		}
		BillItemVerification item = dao.getItems(Collections.singletonList(globalBillId)).get(patientServiceBillId);
		if (item == null) {
			item = newItem(globalBillId, patientServiceBillId);
		}
		if (!stage.isReviewable(item.getStatus())) {
			throw new APIException("This item is " + item.getStatus().getLabel().toLowerCase()
					+ ", so it can't be decided during the " + stage.getLabel().toLowerCase() + ".");
		}
		BillItemVerificationStatus status = accept ? stage.getAcceptStatus() : stage.getRejectStatus();
		BillVerificationReason reason = status.isReasonRequired() ? getOrCreateReason(status.getReasonType(), reasonId, otherReason) : null;
		save(item, status, reason, note);
		return item;
	}

	@Override
	public int decideAll(Integer globalBillId, boolean accept, Integer reasonId, String otherReason, String note) {
		BillVerificationStage stage = getStageToActAt(globalBillId);
		checkCanAct(globalBillId, stage);
		Map<Integer, BillItemVerification> items = dao.getItems(Collections.singletonList(globalBillId));
		List<Integer> awaiting = new ArrayList<Integer>();
		for (Integer itemId : getActiveItemIds(globalBillId)) {
			if (stage.isAwaitingDecision(getStatus(items, itemId))) {
				awaiting.add(itemId);
			}
		}
		if (awaiting.isEmpty()) {
			throw new APIException("Every item already has a decision at the " + stage.getLabel().toLowerCase() + ".");
		}
		BillItemVerificationStatus status = accept ? stage.getAcceptStatus() : stage.getRejectStatus();
		BillVerificationReason reason = status.isReasonRequired() ? getOrCreateReason(status.getReasonType(), reasonId, otherReason) : null;
		for (Integer itemId : awaiting) {
			BillItemVerification item = items.get(itemId);
			save(item == null ? newItem(globalBillId, itemId) : item, status, reason, note);
		}
		return awaiting.size();
	}

	private BillItemVerification newItem(Integer globalBillId, Integer patientServiceBillId) {
		BillItemVerification item = new BillItemVerification();
		item.setPatientServiceBillId(patientServiceBillId);
		item.setGlobalBillId(globalBillId);
		return item;
	}

	private void save(BillItemVerification item, BillItemVerificationStatus status, BillVerificationReason reason, String note) {
		item.setStatus(status);
		item.setReason(reason);
		item.setNote(limit(StringUtils.trimToNull(note), MAX_NOTE_LENGTH, "The note"));
		dao.saveItem(item);
		dao.saveEvent(BillVerificationEvent.forItem(item));
	}

	@Override
	public BillVerificationStage submit(Integer globalBillId) {
		BillVerificationStage stage = getStageToActAt(globalBillId);
		checkCanAct(globalBillId, stage);
		List<Integer> itemIds = getActiveItemIds(globalBillId);
		if (itemIds.isEmpty()) {
			throw new APIException("This bill has no items to verify.");
		}
		Map<Integer, BillItemVerification> items = dao.getItems(Collections.singletonList(globalBillId));
		int awaiting = 0;
		boolean anyNeedsNextStep = false;
		for (Integer itemId : itemIds) {
			BillItemVerificationStatus status = getStatus(items, itemId);
			if (stage.isAwaitingDecision(status)) {
				awaiting++;
			}
			if (needsNextStep(stage, status)) {
				anyNeedsNextStep = true;
			}
		}
		if (awaiting > 0) {
			throw new APIException(awaiting + (awaiting == 1 ? " item still needs" : " items still need")
					+ " a decision before the " + stage.getLabel().toLowerCase() + " can be submitted.");
		}
		BillVerificationStage next = anyNeedsNextStep ? nextStage(stage) : BillVerificationStage.CLOSED;
		saveStage(globalBillId, next);
		log.info("Verification of global bill " + globalBillId + " moved from " + stage + " to " + next);
		return next;
	}

	/**
	 * @return the step the bill is at; a bill sent back to the facility review because it has new items to decide is
	 * moved there first, which is recorded in its audit trail
	 */
	private BillVerificationStage getStageToActAt(Integer globalBillId) {
		BillVerificationStage stage = getStage(globalBillId);
		BillVerification saved = dao.getBillVerifications(Collections.singletonList(globalBillId)).get(globalBillId);
		if (saved != null && saved.getStage() != stage) {
			log.info("Global bill " + globalBillId + " has items to decide added after the facility review, so it goes back to "
					+ stage + " from " + saved.getStage());
			saveStage(globalBillId, stage);
		}
		return stage;
	}

	/**
	 * Moves the bill to the given step, and records it in the audit trail of the bill
	 */
	private void saveStage(Integer globalBillId, BillVerificationStage stage) {
		BillVerification verification = dao.getBillVerifications(Collections.singletonList(globalBillId)).get(globalBillId);
		if (verification == null) {
			verification = new BillVerification(globalBillId, stage);
		}
		verification.setStage(stage);
		dao.saveBillVerification(verification);
		dao.saveEvent(BillVerificationEvent.forStage(globalBillId, stage));
	}

	/**
	 * @return how many of the given bills at the facility review are ready to send to the insurer, and how many are not
	 */
	@Override
	public BillVerificationBulkResult getBulkSendSummary(Collection<Integer> globalBillIds) {
		BillVerificationBulkResult ret = new BillVerificationBulkResult();
		for (Integer globalBillId : getReadyToSend(globalBillIds, ret)) {
			ret.addReady();
		}
		return ret;
	}

	/**
	 * Sends to the insurer every one of the given bills that is at the facility review and whose every item the
	 * facility has decided.  The other bills stay where they are.
	 * @return how many bills were sent, closed, or left at the facility review
	 */
	@Override
	public BillVerificationBulkResult sendAllToInsurer(Collection<Integer> globalBillIds) {
		if (!hasPrivilege(PRIVILEGE_FACILITY)) {
			throw new APIAuthenticationException("Only facility staff can send bills to the insurer.");
		}
		BillVerificationBulkResult ret = new BillVerificationBulkResult();
		for (Integer globalBillId : getReadyToSend(globalBillIds, ret)) {
			ret.addReady();
			if (submit(globalBillId) == BillVerificationStage.CLOSED) {
				ret.addClosed();
			}
			else {
				ret.addSentToInsurer();
			}
		}
		log.info("Sent " + ret.getSentToInsurer() + " bills to the insurer and closed " + ret.getClosed()
				+ "; " + ret.getNotReady() + " still have items to decide");
		return ret;
	}

	/**
	 * @return the given bills at the facility review whose every item the facility has decided.  Counts the bills at
	 * the facility review that are not ready in the given result.
	 */
	private List<Integer> getReadyToSend(Collection<Integer> globalBillIds, BillVerificationBulkResult result) {
		List<Integer> ret = new ArrayList<Integer>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<Integer> atFacilityReview = new ArrayList<Integer>();
		for (Map.Entry<Integer, BillVerificationStage> entry : getStages(getVerifiedBills(globalBillIds)).entrySet()) {
			if (entry.getValue() == BillVerificationStage.FACILITY_REVIEW) {
				atFacilityReview.add(entry.getKey());
			}
		}
		Map<Integer, Map<BillItemVerificationStatus, Integer>> counts = getItemStatusCounts(atFacilityReview);
		for (Integer globalBillId : atFacilityReview) {
			Map<BillItemVerificationStatus, Integer> statusCounts = counts.get(globalBillId);
			if (statusCounts == null || statusCounts.isEmpty()) {
				result.addNoItems();
				continue;
			}
			int undecided = 0;
			for (Map.Entry<BillItemVerificationStatus, Integer> count : statusCounts.entrySet()) {
				if (count.getKey() != BillItemVerificationStatus.FACILITY_ACCEPTED
						&& count.getKey() != BillItemVerificationStatus.FACILITY_REJECTED) {
					undecided += count.getValue();
				}
			}
			if (undecided > 0) {
				result.addNotReady();
			}
			else {
				ret.add(globalBillId);
			}
		}
		Collections.sort(ret);
		return ret;
	}

	/**
	 * @return how many of the given bills waiting for the insurer, at the insurer review or the final decision, have
	 * every item decided, so the insurer can submit them together
	 */
	@Override
	public BillVerificationBulkResult getInsurerBulkSummary(Collection<Integer> globalBillIds) {
		BillVerificationBulkResult ret = new BillVerificationBulkResult();
		for (Integer globalBillId : getReadyForInsurer(globalBillIds, ret)) {
			ret.addReady();
		}
		return ret;
	}

	/**
	 * Submits the review of every one of the given bills that is waiting for the insurer, at the insurer review or the
	 * final decision, and whose every item the insurer has decided.  A bill with rejected items goes back to the
	 * facility, the others are closed.  The other bills stay where they are.
	 * @return how many bills went back to the facility, were closed, or still have items to decide
	 */
	@Override
	public BillVerificationBulkResult submitAllInsurerReviews(Collection<Integer> globalBillIds) {
		if (!hasPrivilege(PRIVILEGE_INSURER)) {
			throw new APIAuthenticationException("Only the insurer's verifier can submit the reviews of the insurer.");
		}
		BillVerificationBulkResult ret = new BillVerificationBulkResult();
		for (Integer globalBillId : getReadyForInsurer(globalBillIds, ret)) {
			ret.addReady();
			try {
				if (submit(globalBillId) == BillVerificationStage.CLOSED) {
					ret.addClosed();
				}
				else {
					ret.addSentToFacility();
				}
			}
			catch (APIException e) {
				// For example a bill of an insurance the user does not verify for: it stays where it is
				log.debug("Review of global bill " + globalBillId + " not submitted: " + e.getMessage());
				ret.addRefused();
			}
		}
		log.info("Submitted the insurer review of " + (ret.getClosed() + ret.getSentToFacility()) + " bills: "
				+ ret.getClosed() + " closed, " + ret.getSentToFacility() + " sent back to the facility; "
				+ ret.getNotReady() + " still have items to decide, " + ret.getRefused() + " refused");
		return ret;
	}

	/**
	 * @return the given bills waiting for the insurer whose every item to decide at their step has a decision.  Counts
	 * the bills waiting for the insurer that are not ready in the given result.
	 */
	private List<Integer> getReadyForInsurer(Collection<Integer> globalBillIds, BillVerificationBulkResult result) {
		List<Integer> ret = new ArrayList<Integer>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		Map<Integer, BillVerificationStage> waiting = new HashMap<Integer, BillVerificationStage>();
		for (Map.Entry<Integer, BillVerificationStage> entry : getStages(getVerifiedBills(globalBillIds)).entrySet()) {
			if (entry.getValue().getActor() == BillVerificationStage.Actor.INSURER) {
				waiting.put(entry.getKey(), entry.getValue());
			}
		}
		Map<Integer, Map<BillItemVerificationStatus, Integer>> counts = getItemStatusCounts(waiting.keySet());
		for (Map.Entry<Integer, BillVerificationStage> entry : waiting.entrySet()) {
			Map<BillItemVerificationStatus, Integer> statusCounts = counts.get(entry.getKey());
			if (statusCounts == null || statusCounts.isEmpty()) {
				result.addNoItems();
				continue;
			}
			int awaiting = 0;
			for (Map.Entry<BillItemVerificationStatus, Integer> count : statusCounts.entrySet()) {
				if (entry.getValue().isAwaitingDecision(count.getKey())) {
					awaiting += count.getValue();
				}
			}
			if (awaiting > 0) {
				result.addNotReady();
			}
			else {
				ret.add(entry.getKey());
			}
		}
		Collections.sort(ret);
		return ret;
	}

	/**
	 * @return for each of the given bills that has items still billed, how many of them have each status; an item
	 * never decided is pending
	 */
	private Map<Integer, Map<BillItemVerificationStatus, Integer>> getItemStatusCounts(Collection<Integer> globalBillIds) {
		Map<Integer, Map<BillItemVerificationStatus, Integer>> ret = new HashMap<Integer, Map<BillItemVerificationStatus, Integer>>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		Map<Integer, BillItemVerification> items = dao.getItems(globalBillIds);
		for (Map.Entry<Integer, List<Integer>> entry : dao.getActiveItemIds(globalBillIds).entrySet()) {
			Map<BillItemVerificationStatus, Integer> counts = new HashMap<BillItemVerificationStatus, Integer>();
			for (Integer itemId : entry.getValue()) {
				BillItemVerificationStatus status = getStatus(items, itemId);
				counts.put(status, counts.containsKey(status) ? counts.get(status) + 1 : 1);
			}
			ret.put(entry.getKey(), counts);
		}
		return ret;
	}

	private List<Integer> getActiveItemIds(Integer globalBillId) {
		List<Integer> ret = dao.getActiveItemIds(Collections.singletonList(globalBillId)).get(globalBillId);
		return ret == null ? new ArrayList<Integer>() : ret;
	}

	private Integer getInsuranceId(Integer globalBillId) {
		Object[] insurance = dao.getInsurances(Collections.singletonList(globalBillId)).get(globalBillId);
		return insurance == null ? null : (Integer) insurance[0];
	}

	/**
	 * @return true if an item with the given status at the end of the given step needs the step after it
	 */
	private boolean needsNextStep(BillVerificationStage stage, BillItemVerificationStatus status) {
		switch (stage) {
			case FACILITY_REVIEW:
				return status == BillItemVerificationStatus.FACILITY_ACCEPTED;
			case INSURER_REVIEW:
				return status == BillItemVerificationStatus.INSURER_REJECTED;
			case FACILITY_RESPONSE:
				return status == BillItemVerificationStatus.DISPUTED;
			default:
				return false;
		}
	}

	private BillVerificationStage nextStage(BillVerificationStage stage) {
		switch (stage) {
			case FACILITY_REVIEW:
				return BillVerificationStage.INSURER_REVIEW;
			case INSURER_REVIEW:
				return BillVerificationStage.FACILITY_RESPONSE;
			case FACILITY_RESPONSE:
				return BillVerificationStage.FINAL_REVIEW;
			default:
				return BillVerificationStage.CLOSED;
		}
	}

	private BillItemVerificationStatus getStatus(Map<Integer, BillItemVerification> items, Integer itemId) {
		BillItemVerification item = items.get(itemId);
		return item == null ? BillItemVerificationStatus.PENDING : item.getStatus();
	}

	/**
	 * @return the reason chosen, or the reason typed: an existing reason with the same name, or a new one
	 */
	private BillVerificationReason getOrCreateReason(BillVerificationReason.Type type, Integer reasonId, String otherReason) {
		String typed = StringUtils.trimToNull(otherReason);
		if (typed != null) {
			typed = limit(typed.replaceAll("\\s+", " "), MAX_REASON_LENGTH, "The reason");
			BillVerificationReason reason = dao.getReasonByName(type, typed);
			if (reason == null) {
				reason = dao.saveReason(new BillVerificationReason(type, typed));
			}
			return reason;
		}
		if (reasonId == null) {
			throw new APIException(type == BillVerificationReason.Type.DISPUTE
					? "Choose or type the reason for disputing the rejection." : "Choose or type the reason for rejecting the item.");
		}
		BillVerificationReason reason = dao.getReason(reasonId);
		if (reason == null || Boolean.TRUE.equals(reason.getRetired()) || reason.getType() != type) {
			throw new APIException("The reason chosen is not available. Choose another one or type it.");
		}
		return reason;
	}

	/**
	 * Checks that the current user can act at the given step of the bill: that the step is not over, that the user
	 * acts at it, and that an insurer's verifier works for the insurance of the bill
	 */
	private void checkCanAct(Integer globalBillId, BillVerificationStage stage) {
		if (!appliesToBill(globalBillId)) {
			throw new APIException("The bills of this insurance are not verified.");
		}
		if (stage.getActor() == null) {
			throw new APIException("The verification of this bill is closed.");
		}
		if (stage.getActor() == BillVerificationStage.Actor.FACILITY) {
			if (!hasPrivilege(PRIVILEGE_FACILITY)) {
				throw new APIAuthenticationException("Only facility staff can act during the " + stage.getLabel().toLowerCase() + ".");
			}
			return;
		}
		if (!hasPrivilege(PRIVILEGE_INSURER)) {
			throw new APIAuthenticationException("Only the insurer's verifier can act during the " + stage.getLabel().toLowerCase() + ".");
		}
		List<Integer> verifierInsuranceIds = getVerifierInsuranceIds();
		if (verifierInsuranceIds.isEmpty() && isInsurerOnly()) {
			throw new APIAuthenticationException("Your account is not linked to an insurance. Ask an administrator to set "
					+ USER_PROPERTY_INSURANCE_ID + " on your account.");
		}
		if (!verifierInsuranceIds.isEmpty() && !verifierInsuranceIds.contains(getInsuranceId(globalBillId))) {
			throw new APIAuthenticationException("This bill is for an insurance you don't verify for.");
		}
	}

	private String limit(String value, int maxLength, String what) {
		if (value != null && value.length() > maxLength) {
			throw new APIException(what + " is too long: use at most " + maxLength + " characters.");
		}
		return value;
	}

	protected String getScopeSetting() {
		return Context.getAdministrationService().getGlobalProperty(GLOBAL_PROPERTY_INSURANCES);
	}

	protected boolean hasPrivilege(String privilege) {
		return Context.hasPrivilege(privilege);
	}

	protected User getAuthenticatedUser() {
		User user = Context.getAuthenticatedUser();
		if (user == null || user.getUserId() == null) {
			return user;
		}
		// The user kept in the session is the one that logged in: read it again, so a change an administrator makes to
		// the insurances of a verifier applies without them logging out
		try {
			Context.addProxyPrivilege(PrivilegeConstants.GET_USERS);
			User stored = Context.getUserService().getUser(user.getUserId());
			return stored == null ? user : stored;
		}
		catch (RuntimeException e) {
			log.debug("Unable to read the current user again", e);
			return user;
		}
		finally {
			Context.removeProxyPrivilege(PrivilegeConstants.GET_USERS);
		}
	}
}
