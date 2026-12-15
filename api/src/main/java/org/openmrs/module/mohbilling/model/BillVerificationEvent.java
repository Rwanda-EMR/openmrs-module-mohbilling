package org.openmrs.module.mohbilling.model;

import org.openmrs.BaseOpenmrsData;

/**
 * Something done in the verification of a global bill: a decision on one of its items, or the move to a step.  The
 * events of a bill are its audit trail, and are never changed.
 */
public class BillVerificationEvent extends BaseOpenmrsData {

	private Integer billVerificationEventId;

	private Integer globalBillId;

	private Integer patientServiceBillId;

	/**
	 * The status the item was moved to, or the step the bill was moved to
	 */
	private String status;

	private BillVerificationReason reason;

	private String note;

	public BillVerificationEvent() {
	}

	public static BillVerificationEvent forItem(BillItemVerification item) {
		BillVerificationEvent ret = new BillVerificationEvent();
		ret.globalBillId = item.getGlobalBillId();
		ret.patientServiceBillId = item.getPatientServiceBillId();
		ret.status = item.getStatus().name();
		ret.reason = item.getReason();
		ret.note = item.getNote();
		return ret;
	}

	public static BillVerificationEvent forStage(Integer globalBillId, BillVerificationStage stage) {
		BillVerificationEvent ret = new BillVerificationEvent();
		ret.globalBillId = globalBillId;
		ret.status = stage.name();
		return ret;
	}

	@Override
	public Integer getId() {
		return billVerificationEventId;
	}

	@Override
	public void setId(Integer id) {
		this.billVerificationEventId = id;
	}

	public Integer getBillVerificationEventId() {
		return billVerificationEventId;
	}

	public void setBillVerificationEventId(Integer billVerificationEventId) {
		this.billVerificationEventId = billVerificationEventId;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	/**
	 * @return the item decided, or null if the event is the move to a step
	 */
	public Integer getPatientServiceBillId() {
		return patientServiceBillId;
	}

	public void setPatientServiceBillId(Integer patientServiceBillId) {
		this.patientServiceBillId = patientServiceBillId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	/**
	 * @return the status the item was moved to, or null if the event is the move to a step or the status is unknown
	 */
	public BillItemVerificationStatus getItemStatus() {
		return patientServiceBillId == null ? null : valueOf(BillItemVerificationStatus.class, status);
	}

	/**
	 * @return the step the bill was moved to, or null if the event is a decision on an item or the step is unknown
	 */
	public BillVerificationStage getStage() {
		return patientServiceBillId != null ? null : valueOf(BillVerificationStage.class, status);
	}

	public BillVerificationReason getReason() {
		return reason;
	}

	public void setReason(BillVerificationReason reason) {
		this.reason = reason;
	}

	public String getReasonName() {
		return reason == null ? null : reason.getName();
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	/**
	 * @return the user who did it
	 */
	public String getUsername() {
		return getCreator() == null ? null : getCreator().getUsername();
	}

	private static <T extends Enum<T>> T valueOf(Class<T> type, String name) {
		try {
			return name == null ? null : Enum.valueOf(type, name);
		}
		catch (IllegalArgumentException e) {
			return null;
		}
	}
}
