package org.openmrs.module.mohbilling.model;

import java.math.BigDecimal;
import java.util.Date;

/**
 * One voucher-level Bill Report vs Insurance Report comparison row for reconciliation.
 */
public class ReconciliationBillSummaryItem {

	private Integer globalBillId;
	private Integer admissionId;
	private String voucherId;
	private String patientNames;
	private String patientIdentifier;
	private String patientNid;
	private String insuranceName;
	private Date admissionDate;
	private Date dischargeDate;
	private int itemCount;
	private BigDecimal billTotal100 = BigDecimal.ZERO;
	private BigDecimal billCoPayment = BigDecimal.ZERO;
	private BigDecimal billRssb = BigDecimal.ZERO;
	private BigDecimal insuranceTotal100;
	private BigDecimal insuranceCoPayment;
	private BigDecimal insuranceRssb;
	private Boolean recoveryLocked = Boolean.FALSE;

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public Integer getAdmissionId() {
		return admissionId;
	}

	public void setAdmissionId(Integer admissionId) {
		this.admissionId = admissionId;
	}

	public String getVoucherId() {
		return voucherId;
	}

	public void setVoucherId(String voucherId) {
		this.voucherId = voucherId;
	}

	public String getPatientNames() {
		return patientNames;
	}

	public void setPatientNames(String patientNames) {
		this.patientNames = patientNames;
	}

	public String getPatientIdentifier() {
		return patientIdentifier;
	}

	public void setPatientIdentifier(String patientIdentifier) {
		this.patientIdentifier = patientIdentifier;
	}

	public String getPatientNid() {
		return patientNid;
	}

	public void setPatientNid(String patientNid) {
		this.patientNid = patientNid;
	}

	public String getInsuranceName() {
		return insuranceName;
	}

	public void setInsuranceName(String insuranceName) {
		this.insuranceName = insuranceName;
	}

	public Date getAdmissionDate() {
		return admissionDate;
	}

	public void setAdmissionDate(Date admissionDate) {
		this.admissionDate = admissionDate;
	}

	public Date getDischargeDate() {
		return dischargeDate;
	}

	public void setDischargeDate(Date dischargeDate) {
		this.dischargeDate = dischargeDate;
	}

	public int getItemCount() {
		return itemCount;
	}

	public void setItemCount(int itemCount) {
		this.itemCount = itemCount;
	}

	public BigDecimal getBillTotal100() {
		return billTotal100;
	}

	public void setBillTotal100(BigDecimal billTotal100) {
		this.billTotal100 = billTotal100;
	}

	public BigDecimal getBillCoPayment() {
		return billCoPayment;
	}

	public void setBillCoPayment(BigDecimal billCoPayment) {
		this.billCoPayment = billCoPayment;
	}

	public BigDecimal getBillRssb() {
		return billRssb;
	}

	public void setBillRssb(BigDecimal billRssb) {
		this.billRssb = billRssb;
	}

	public BigDecimal getInsuranceTotal100() {
		return insuranceTotal100;
	}

	public void setInsuranceTotal100(BigDecimal insuranceTotal100) {
		this.insuranceTotal100 = insuranceTotal100;
	}

	public BigDecimal getInsuranceCoPayment() {
		return insuranceCoPayment;
	}

	public void setInsuranceCoPayment(BigDecimal insuranceCoPayment) {
		this.insuranceCoPayment = insuranceCoPayment;
	}

	public BigDecimal getInsuranceRssb() {
		return insuranceRssb;
	}

	public void setInsuranceRssb(BigDecimal insuranceRssb) {
		this.insuranceRssb = insuranceRssb;
	}

	public Boolean getRecoveryLocked() {
		return recoveryLocked;
	}

	public void setRecoveryLocked(Boolean recoveryLocked) {
		this.recoveryLocked = recoveryLocked;
	}
}
