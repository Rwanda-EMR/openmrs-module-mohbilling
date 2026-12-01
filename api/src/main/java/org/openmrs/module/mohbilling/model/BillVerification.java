package org.openmrs.module.mohbilling.model;

import org.openmrs.BaseOpenmrsData;

/**
 * The step of the verification a global bill is at.  A bill without one is at the facility review.
 */
public class BillVerification extends BaseOpenmrsData {

	private Integer billVerificationId;

	private Integer globalBillId;

	private BillVerificationStage stage;

	public BillVerification() {
	}

	public BillVerification(Integer globalBillId, BillVerificationStage stage) {
		this.globalBillId = globalBillId;
		this.stage = stage;
	}

	@Override
	public Integer getId() {
		return billVerificationId;
	}

	@Override
	public void setId(Integer id) {
		this.billVerificationId = id;
	}

	public Integer getBillVerificationId() {
		return billVerificationId;
	}

	public void setBillVerificationId(Integer billVerificationId) {
		this.billVerificationId = billVerificationId;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public BillVerificationStage getStage() {
		return stage;
	}

	public void setStage(BillVerificationStage stage) {
		this.stage = stage;
	}
}
