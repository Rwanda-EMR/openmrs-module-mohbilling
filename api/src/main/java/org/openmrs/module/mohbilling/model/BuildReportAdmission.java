package org.openmrs.module.mohbilling.model;

/**
 * One live admission on a Build Report day, with whether its Bill or Insurance ETL is still missing.
 */
public class BuildReportAdmission {

	private Integer admissionId;
	private String patientName;
	private Integer globalBillId;
	private String voucherId;
	private boolean hasBillEtl;
	private boolean hasInsuranceEtl;
	private boolean unbuilt;

	public Integer getAdmissionId() {
		return admissionId;
	}

	public void setAdmissionId(Integer admissionId) {
		this.admissionId = admissionId;
	}

	public String getPatientName() {
		return patientName;
	}

	public void setPatientName(String patientName) {
		this.patientName = patientName;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public String getVoucherId() {
		return voucherId;
	}

	public void setVoucherId(String voucherId) {
		this.voucherId = voucherId;
	}

	public boolean isHasBillEtl() {
		return hasBillEtl;
	}

	public void setHasBillEtl(boolean hasBillEtl) {
		this.hasBillEtl = hasBillEtl;
	}

	public boolean isHasInsuranceEtl() {
		return hasInsuranceEtl;
	}

	public void setHasInsuranceEtl(boolean hasInsuranceEtl) {
		this.hasInsuranceEtl = hasInsuranceEtl;
	}

	public boolean isUnbuilt() {
		return unbuilt;
	}

	public void setUnbuilt(boolean unbuilt) {
		this.unbuilt = unbuilt;
	}
}
