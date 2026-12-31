package org.openmrs.module.mohbilling.model;

import java.math.BigDecimal;
import java.util.Date;

/**
 * One Insurance Report ETL month slice for the Build Report admission comparison.
 */
public class BuildReportInsuranceRow {

	private Date reportPeriodMonth;
	private String beneficiaryName;
	private String voucherId;
	private BigDecimal total100;
	private BigDecimal totalPatient;
	private BigDecimal totalInsurance;

	public Date getReportPeriodMonth() {
		return reportPeriodMonth;
	}

	public void setReportPeriodMonth(Date reportPeriodMonth) {
		this.reportPeriodMonth = reportPeriodMonth;
	}

	public String getBeneficiaryName() {
		return beneficiaryName;
	}

	public void setBeneficiaryName(String beneficiaryName) {
		this.beneficiaryName = beneficiaryName;
	}

	public String getVoucherId() {
		return voucherId;
	}

	public void setVoucherId(String voucherId) {
		this.voucherId = voucherId;
	}

	public BigDecimal getTotal100() {
		return total100;
	}

	public void setTotal100(BigDecimal total100) {
		this.total100 = total100;
	}

	public BigDecimal getTotalPatient() {
		return totalPatient;
	}

	public void setTotalPatient(BigDecimal totalPatient) {
		this.totalPatient = totalPatient;
	}

	public BigDecimal getTotalInsurance() {
		return totalInsurance;
	}

	public void setTotalInsurance(BigDecimal totalInsurance) {
		this.totalInsurance = totalInsurance;
	}
}
