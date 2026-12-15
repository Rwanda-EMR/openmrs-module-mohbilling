/**
 *
 */
package org.openmrs.module.mohbilling.model;

import org.openmrs.User;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author emr
 *
 */
public class GlobalBill {

	private Integer globalBillId;

	private Admission admission;

	private String billIdentifier;

	private BigDecimal globalAmount = new BigDecimal(0);

	private Set<Consommation> consommations;

	private Date createdDate;

	private User creator;

	private Date closingDate;

	private User closedBy;

	private Boolean closed = Boolean.FALSE;;

	/** When true, Recovery has locked this bill for verification; billing must not add/edit lines. */
	private Boolean recoveryLocked = Boolean.FALSE;

	private User recoveryLockedBy;

	private Date recoveryLockedDate;

	private String recoveryLockReason;

	private Boolean voided = false;

	private User voidedBy;

	private Date voidedDate;

	private String voidReason;

	private Insurance insurance;

	private String closingReason;

	private String editingReason;

	private User editedBy;

	private String rhipVoucherCode;

	private String rhipVoucherReferenceNumber;

	public String getClosingReason() {
		return closingReason;
	}

	public void setClosingReason(String closingReason) {
		this.closingReason = closingReason;
	}

	public String getEditingReason() {
		return editingReason;
	}

	public void setEditingReason(String editingReason) {
		this.editingReason = editingReason;
	}

	public User getEditedBy() {
		return editedBy;
	}

	public void setEditedBy(User editedBy) {
		this.editedBy = editedBy;
	}

	public Insurance getInsurance() {
		return insurance;
	}

	public void setInsurance(Insurance insurance) {
		this.insurance = insurance;
	}

	public String getRhipVoucherCode() {
		return rhipVoucherCode;
	}

	public void setRhipVoucherCode(String rhipVoucherCode) {
		this.rhipVoucherCode = rhipVoucherCode;
	}

	public String getRhipVoucherReferenceNumber() {
		return rhipVoucherReferenceNumber;
	}

	public void setRhipVoucherReferenceNumber(String rhipVoucherReferenceNumber) {
		this.rhipVoucherReferenceNumber = rhipVoucherReferenceNumber;
	}



	/**
	 * @return the globalBillId
	 */
	public Integer getGlobalBillId() {
		return globalBillId;
	}

	/**
	 * @param globalBillId the globalBillId to set
	 */
	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	/**
	 * @return the admission
	 */
	public Admission getAdmission() {
		return admission;
	}

	/**
	 * @param admission the admission to set
	 */
	public void setAdmission(Admission admission) {
		this.admission = admission;
	}

	/**
	 * @return the billIdentifier
	 */
	public String getBillIdentifier() {
		return billIdentifier;
	}

	/**
	 * @return the globalAmount
	 */
	public BigDecimal getGlobalAmount() {
		return globalAmount;
	}

	/**
	 * @param globalAmount the globalAmount to set
	 */
	public void setGlobalAmount(BigDecimal globalAmount) {
		this.globalAmount = globalAmount;
	}

	/**
	 * @param billIdentifier the billIdentifier to set
	 */
	public void setBillIdentifier(String billIdentifier) {
		this.billIdentifier = billIdentifier;
	}

	/**
	 * @return the consommations
	 */
	public Set<Consommation> getConsommations() {
		return consommations;
	}

	/**
	 * @param consommations the consommations to set
	 */
	public void setConsommations(Set<Consommation> consommations) {
		this.consommations = consommations;
	}

	/**
	 * @return the createdDate
	 */
	public Date getCreatedDate() {
		return createdDate;
	}

	/**
	 * @param createdDate the createdDate to set
	 */
	public void setCreatedDate(Date createdDate) {
		this.createdDate = createdDate;
	}

	/**
	 * @return the creator
	 */
	public User getCreator() {
		return creator;
	}

	/**
	 * @param creator the creator to set
	 */
	public void setCreator(User creator) {
		this.creator = creator;
	}

	/**
	 * @return the closingDate
	 */
	public Date getClosingDate() {
		return closingDate;
	}

	/**
	 * @param closingDate the closingDate to set
	 */
	public void setClosingDate(Date closingDate) {
		this.closingDate = closingDate;
	}

	/**
	 * @return the closedBy
	 */
	public User getClosedBy() {
		return closedBy;
	}

	/**
	 * @return the closed
	 */
	public Boolean getClosed() {
		return closed;
	}


	/**
	 * @return
	 */
	public Boolean isClosed(){
		return closed;
	}

	/**
	 * @param closed the closed to set
	 */
	public void setClosed(Boolean closed) {
		this.closed = closed;
	}

	/**
	 * @param closedBy the closedBy to set
	 */
	public void setClosedBy(User closedBy) {
		this.closedBy = closedBy;
	}

	public Boolean getRecoveryLocked() {
		return recoveryLocked;
	}

	public Boolean isRecoveryLocked() {
		return Boolean.TRUE.equals(recoveryLocked);
	}

	public void setRecoveryLocked(Boolean recoveryLocked) {
		this.recoveryLocked = recoveryLocked;
	}

	public User getRecoveryLockedBy() {
		return recoveryLockedBy;
	}

	public void setRecoveryLockedBy(User recoveryLockedBy) {
		this.recoveryLockedBy = recoveryLockedBy;
	}

	public Date getRecoveryLockedDate() {
		return recoveryLockedDate;
	}

	public void setRecoveryLockedDate(Date recoveryLockedDate) {
		this.recoveryLockedDate = recoveryLockedDate;
	}

	public String getRecoveryLockReason() {
		return recoveryLockReason;
	}

	public void setRecoveryLockReason(String recoveryLockReason) {
		this.recoveryLockReason = recoveryLockReason;
	}

	/**
	 * @return the voided
	 */
	public Boolean getVoided() {
		return voided;
	}

	/**
	 * @param voided the voided to set
	 */
	public void setVoided(Boolean voided) {
		this.voided = voided;
	}

	/**
	 * @return the voidedBy
	 */
	public User getVoidedBy() {
		return voidedBy;
	}

	/**
	 * @param voidedBy the voidedBy to set
	 */
	public void setVoidedBy(User voidedBy) {
		this.voidedBy = voidedBy;
	}

	/**
	 * @return the voidedDate
	 */
	public Date getVoidedDate() {
		return voidedDate;
	}

	/**
	 * @param voidedDate the voidedDate to set
	 */
	public void setVoidedDate(Date voidedDate) {
		this.voidedDate = voidedDate;
	}

	/**
	 * @return the voidReason
	 */
	public String getVoidReason() {
		return voidReason;
	}

	/**
	 * @param voidReason the voidReason to set
	 */
	public void setVoidReason(String voidReason) {
		this.voidReason = voidReason;
	}
	public void addConsommation(Consommation consommation){

		if (consommations == null)
			consommations = new TreeSet<Consommation>();
		if (consommation != null) {
			consommation.setGlobalBill(this);
			consommations.add(consommation);
		}
	}




}
