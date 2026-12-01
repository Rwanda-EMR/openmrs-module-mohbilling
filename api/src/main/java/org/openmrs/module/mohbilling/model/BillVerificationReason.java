package org.openmrs.module.mohbilling.model;

import org.openmrs.BaseOpenmrsMetadata;

/**
 * A reason for rejecting a bill item, or for disputing the rejection of one.  The list starts empty: each reason
 * typed as "Other" is saved and offered from then on.
 */
public class BillVerificationReason extends BaseOpenmrsMetadata {

	public enum Type {
		REJECTION, DISPUTE
	}

	private Integer reasonId;

	private Type type;

	public BillVerificationReason() {
	}

	public BillVerificationReason(Type type, String name) {
		this.type = type;
		setName(name);
	}

	@Override
	public Integer getId() {
		return reasonId;
	}

	@Override
	public void setId(Integer id) {
		this.reasonId = id;
	}

	public Integer getReasonId() {
		return reasonId;
	}

	public void setReasonId(Integer reasonId) {
		this.reasonId = reasonId;
	}

	public Type getType() {
		return type;
	}

	public void setType(Type type) {
		this.type = type;
	}
}
