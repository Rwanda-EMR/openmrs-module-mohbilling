package org.openmrs.module.mohbilling.model;

import org.openmrs.BaseOpenmrsData;
import org.openmrs.User;

import java.util.Date;

/**
 * The latest decision on an item of a global bill, with the reason given for it.  An item without one is pending.
 */
public class BillItemVerification extends BaseOpenmrsData {

	private Integer billItemVerificationId;

	private Integer patientServiceBillId;

	private Integer globalBillId;

	private BillItemVerificationStatus status = BillItemVerificationStatus.PENDING;

	private BillVerificationReason reason;

	private String note;

	@Override
	public Integer getId() {
		return billItemVerificationId;
	}

	@Override
	public void setId(Integer id) {
		this.billItemVerificationId = id;
	}

	public Integer getBillItemVerificationId() {
		return billItemVerificationId;
	}

	public void setBillItemVerificationId(Integer billItemVerificationId) {
		this.billItemVerificationId = billItemVerificationId;
	}

	public Integer getPatientServiceBillId() {
		return patientServiceBillId;
	}

	public void setPatientServiceBillId(Integer patientServiceBillId) {
		this.patientServiceBillId = patientServiceBillId;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public BillItemVerificationStatus getStatus() {
		return status;
	}

	public void setStatus(BillItemVerificationStatus status) {
		this.status = status;
	}

	public BillVerificationReason getReason() {
		return reason;
	}

	public void setReason(BillVerificationReason reason) {
		this.reason = reason;
	}

	public Integer getReasonId() {
		return reason == null ? null : reason.getReasonId();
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
	 * @return who made the latest decision
	 */
	public User getDecidedBy() {
		return getChangedBy() != null ? getChangedBy() : getCreator();
	}

	/**
	 * @return when the latest decision was made
	 */
	public Date getDateDecided() {
		return getDateChanged() != null ? getDateChanged() : getDateCreated();
	}
}
