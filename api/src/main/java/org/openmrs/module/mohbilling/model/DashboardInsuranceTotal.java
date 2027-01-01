package org.openmrs.module.mohbilling.model;

import java.math.BigDecimal;

/**
 * Bill Report and Insurance Report 100% totals for one insurer in one item-created month window.
 */
public class DashboardInsuranceTotal {

	private Integer insuranceId;
	private String insuranceName;
	private BigDecimal billTotal100 = BigDecimal.ZERO;
	private BigDecimal insuranceTotal100 = BigDecimal.ZERO;

	public Integer getInsuranceId() {
		return insuranceId;
	}

	public void setInsuranceId(Integer insuranceId) {
		this.insuranceId = insuranceId;
	}

	public String getInsuranceName() {
		return insuranceName;
	}

	public void setInsuranceName(String insuranceName) {
		this.insuranceName = insuranceName;
	}

	public BigDecimal getBillTotal100() {
		return billTotal100;
	}

	public void setBillTotal100(BigDecimal billTotal100) {
		this.billTotal100 = billTotal100 == null ? BigDecimal.ZERO : billTotal100;
	}

	public BigDecimal getInsuranceTotal100() {
		return insuranceTotal100;
	}

	public void setInsuranceTotal100(BigDecimal insuranceTotal100) {
		this.insuranceTotal100 = insuranceTotal100 == null ? BigDecimal.ZERO : insuranceTotal100;
	}
}
