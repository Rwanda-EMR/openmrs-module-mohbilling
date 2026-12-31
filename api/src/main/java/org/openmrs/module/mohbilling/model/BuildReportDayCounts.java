package org.openmrs.module.mohbilling.model;

/**
 * Admission, Bill Report voucher, and Insurance Report voucher counts for one admission date.
 */
public class BuildReportDayCounts {

	private int admissions;
	private int bills;
	private int reports;

	public BuildReportDayCounts() {
	}

	public BuildReportDayCounts(int admissions, int bills, int reports) {
		this.admissions = admissions;
		this.bills = bills;
		this.reports = reports;
	}

	public int getAdmissions() {
		return admissions;
	}

	public void setAdmissions(int admissions) {
		this.admissions = admissions;
	}

	public int getBills() {
		return bills;
	}

	public void setBills(int bills) {
		this.bills = bills;
	}

	public int getReports() {
		return reports;
	}

	public void setReports(int reports) {
		this.reports = reports;
	}
}
