package org.openmrs.module.mohbilling.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Bill Report ETL lines and Insurance Report ETL rows for one admission.
 */
public class BuildReportAdmissionDetail {

	private Integer admissionId;
	private String patientName;
	private Integer globalBillId;
	private String voucherId;
	private List<BuildReportBillLine> billLines = new ArrayList<BuildReportBillLine>();
	private List<BuildReportInsuranceRow> insuranceRows = new ArrayList<BuildReportInsuranceRow>();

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

	public List<BuildReportBillLine> getBillLines() {
		return billLines;
	}

	public void setBillLines(List<BuildReportBillLine> billLines) {
		this.billLines = billLines;
	}

	public List<BuildReportInsuranceRow> getInsuranceRows() {
		return insuranceRows;
	}

	public void setInsuranceRows(List<BuildReportInsuranceRow> insuranceRows) {
		this.insuranceRows = insuranceRows;
	}
}
