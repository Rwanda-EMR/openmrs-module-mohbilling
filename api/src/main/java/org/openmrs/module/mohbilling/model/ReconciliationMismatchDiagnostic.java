package org.openmrs.module.mohbilling.model;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Facts used to explain why Bill Report ETL and Insurance Report ETL totals differ for one global bill.
 */
public class ReconciliationMismatchDiagnostic {

	private Integer globalBillId;
	private Integer insuranceId;
	private int insuranceRows;
	private BigDecimal insuranceTotalAllPeriods = BigDecimal.ZERO;
	private BigDecimal insuranceTotalOutsideWindow = BigDecimal.ZERO;
	private BigDecimal insuranceRate;
	private BigDecimal insuranceFlatFee;
	private Date insuranceLoadedAt;
	private Date billLoadedAt;
	private BigDecimal sourceTotal = BigDecimal.ZERO;
	private BigDecimal sourceTotalBeforeEtlStart = BigDecimal.ZERO;
	private int itemsWithoutQuantity;
	private Date sourceLastChange;

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public Integer getInsuranceId() {
		return insuranceId;
	}

	public void setInsuranceId(Integer insuranceId) {
		this.insuranceId = insuranceId;
	}

	public int getInsuranceRows() {
		return insuranceRows;
	}

	public void setInsuranceRows(int insuranceRows) {
		this.insuranceRows = insuranceRows;
	}

	public BigDecimal getInsuranceTotalAllPeriods() {
		return insuranceTotalAllPeriods;
	}

	public void setInsuranceTotalAllPeriods(BigDecimal insuranceTotalAllPeriods) {
		this.insuranceTotalAllPeriods = zeroIfNull(insuranceTotalAllPeriods);
	}

	public BigDecimal getInsuranceTotalOutsideWindow() {
		return insuranceTotalOutsideWindow;
	}

	public void setInsuranceTotalOutsideWindow(BigDecimal insuranceTotalOutsideWindow) {
		this.insuranceTotalOutsideWindow = zeroIfNull(insuranceTotalOutsideWindow);
	}

	public BigDecimal getInsuranceRate() {
		return insuranceRate;
	}

	public void setInsuranceRate(BigDecimal insuranceRate) {
		this.insuranceRate = insuranceRate;
	}

	public BigDecimal getInsuranceFlatFee() {
		return insuranceFlatFee;
	}

	public void setInsuranceFlatFee(BigDecimal insuranceFlatFee) {
		this.insuranceFlatFee = insuranceFlatFee;
	}

	public Date getInsuranceLoadedAt() {
		return insuranceLoadedAt;
	}

	public void setInsuranceLoadedAt(Date insuranceLoadedAt) {
		this.insuranceLoadedAt = insuranceLoadedAt;
	}

	public Date getBillLoadedAt() {
		return billLoadedAt;
	}

	public void setBillLoadedAt(Date billLoadedAt) {
		this.billLoadedAt = billLoadedAt;
	}

	public BigDecimal getSourceTotal() {
		return sourceTotal;
	}

	public void setSourceTotal(BigDecimal sourceTotal) {
		this.sourceTotal = zeroIfNull(sourceTotal);
	}

	public BigDecimal getSourceTotalBeforeEtlStart() {
		return sourceTotalBeforeEtlStart;
	}

	public void setSourceTotalBeforeEtlStart(BigDecimal sourceTotalBeforeEtlStart) {
		this.sourceTotalBeforeEtlStart = zeroIfNull(sourceTotalBeforeEtlStart);
	}

	public int getItemsWithoutQuantity() {
		return itemsWithoutQuantity;
	}

	public void setItemsWithoutQuantity(int itemsWithoutQuantity) {
		this.itemsWithoutQuantity = itemsWithoutQuantity;
	}

	public Date getSourceLastChange() {
		return sourceLastChange;
	}

	public void setSourceLastChange(Date sourceLastChange) {
		this.sourceLastChange = sourceLastChange;
	}

	private static BigDecimal zeroIfNull(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}
}
