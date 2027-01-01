package org.openmrs.module.mohbilling.db.hibernate;

/**
 * Native SQL for voucher-level Bill Report vs Insurance Report comparison used by reconciliation.
 * Amounts follow the same item-created month as the Bill and Insurance reports.
 */
final class ReconciliationBillSummarySql {

	private static final String BILL_ETL = "moh_bill_bill_report_etl";
	private static final String INSURANCE_ETL = "moh_bill_insurance_report_etl";

	private ReconciliationBillSummarySql() {
	}

	static String countSql(boolean filterInsuranceId, boolean filterGroup) {
		return countSql(filterInsuranceId, filterGroup, false);
	}

	static String countSql(boolean filterInsuranceId, boolean filterGroup, boolean filterAllowedIds) {
		return "SELECT COUNT(DISTINCT global_bill_id) FROM " + BILL_ETL + " "
				+ billWhereSql(filterInsuranceId, filterGroup, filterAllowedIds);
	}

	static String pageSql(boolean filterInsuranceId, boolean filterGroup) {
		return pageSql(filterInsuranceId, filterGroup, false);
	}

	static String pageSql(boolean filterInsuranceId, boolean filterGroup, boolean filterAllowedIds) {
		return pageSql(billWhereSql(filterInsuranceId, filterGroup, filterAllowedIds), true);
	}

	/** One voucher's summary row over every month, for the Recovery voucher search ({@code :globalBillId}). */
	static String globalBillSql() {
		return pageSql("WHERE global_bill_id = :globalBillId ", false);
	}

	/**
	 * One voucher's header from any month, with amounts limited to the selected item-created month
	 * ({@code :globalBillId}, {@code :startDate}, {@code :endDate}).
	 */
	static String globalBillSqlInPeriod() {
		return pageSql("WHERE global_bill_id = :globalBillId ", true);
	}

	private static String pageSql(String billWhere, boolean filterPeriod) {
		String windowIds = "SELECT DISTINCT global_bill_id FROM " + BILL_ETL + " " + billWhere
				+ "AND global_bill_id IS NOT NULL";
		String billPeriod = filterPeriod ? "AND " + billItemMonthPredicate("") : "";
		String insurancePeriod = filterPeriod ? "AND " + insurancePeriodMonthPredicate("") : "";
		return "SELECT bill.global_bill_id AS global_bill_id, "
				+ "COALESCE(gb.admission_id, bill.admission_id) AS admission_id, "
				+ "bill.voucher_id AS voucher_id, "
				+ "bill.patient_names AS patient_names, "
				+ "bill.patient_id AS patient_id, "
				+ "bill.patient_nid AS patient_nid, "
				+ "bill.insurance_name AS insurance_name, "
				+ "bill.admission_date AS admission_date, "
				+ "COALESCE(gb.closing_date, bill.discharge_date) AS discharge_date, "
				+ "full_bill.item_count AS item_count, "
				+ "full_bill.bill_total_100 AS bill_total_100, "
				+ "full_bill.bill_co_payment AS bill_co_payment, "
				+ "full_bill.bill_rssb AS bill_rssb, "
				+ "ins.insurance_total_100 AS insurance_total_100, "
				+ "ins.insurance_total_patient AS insurance_total_patient, "
				+ "ins.insurance_total_insurance AS insurance_total_insurance, "
				+ "COALESCE(gb.recovery_locked, 0) AS recovery_locked "
				+ "FROM ("
				+ "SELECT global_bill_id, "
				+ "MAX(admission_id) AS admission_id, "
				+ "MAX(voucher_id) AS voucher_id, "
				+ "MAX(patient_names) AS patient_names, "
				+ "MAX(patient_id) AS patient_id, "
				+ "MAX(patient_nid) AS patient_nid, "
				+ "MAX(insurance_name) AS insurance_name, "
				+ "MIN(admission_date) AS admission_date, "
				+ "MAX(discharge_date) AS discharge_date "
				+ "FROM " + BILL_ETL + " "
				+ billWhere
				+ "AND global_bill_id IS NOT NULL "
				+ "GROUP BY global_bill_id"
				+ ") bill "
				+ "LEFT JOIN ("
				+ "SELECT global_bill_id, "
				+ "COUNT(*) AS item_count, "
				+ "SUM(COALESCE(total_invoice, 0)) AS bill_total_100, "
				+ "SUM(COALESCE(co_payment, 0)) AS bill_co_payment, "
				+ "SUM(COALESCE(rssb_payment, 0)) AS bill_rssb "
				+ "FROM " + BILL_ETL + " "
				+ "WHERE global_bill_id IN (" + windowIds + ") "
				+ billPeriod
				+ "GROUP BY global_bill_id"
				+ ") full_bill ON full_bill.global_bill_id = bill.global_bill_id "
				+ "LEFT JOIN ("
				+ "SELECT global_bill_id, "
				+ "SUM(COALESCE(total_100, 0)) AS insurance_total_100, "
				+ "SUM(COALESCE(total_patient, 0)) AS insurance_total_patient, "
				+ "SUM(COALESCE(total_insurance, 0)) AS insurance_total_insurance "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE global_bill_id IN (" + windowIds + ") "
				+ insurancePeriod
				+ "GROUP BY global_bill_id"
				+ ") ins ON ins.global_bill_id = bill.global_bill_id "
				+ "LEFT JOIN moh_bill_global_bill gb ON gb.global_bill_id = bill.global_bill_id "
				+ "ORDER BY bill.admission_date ASC, bill.global_bill_id ASC";
	}

	static String dashboardBillTotalsSql() {
		return "SELECT insurance_id AS insurance_id, MAX(insurance_name) AS insurance_name, "
				+ "SUM(COALESCE(total_invoice, 0)) AS total_amount "
				+ "FROM " + BILL_ETL + " "
				+ "WHERE " + billItemMonthPredicate("")
				+ "GROUP BY insurance_id";
	}

	static String dashboardInsuranceTotalsSql() {
		return "SELECT insurance_id AS insurance_id, MAX(insurance_name) AS insurance_name, "
				+ "SUM(COALESCE(total_100, 0)) AS total_amount "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE " + insurancePeriodMonthPredicate("")
				+ "GROUP BY insurance_id";
	}

	static String recoveryLockedIdsSql() {
		return "SELECT global_bill_id FROM moh_bill_global_bill "
				+ "WHERE global_bill_id IN (:globalBillIds) AND COALESCE(recovery_locked, 0) <> 0";
	}

	/** Bill-report lines of these vouchers whose item month is inside the selected window. */
	static String billTotalsByGlobalBillIdsSql() {
		return "SELECT global_bill_id AS global_bill_id, "
				+ "SUM(COALESCE(total_invoice, 0)) AS bill_total_100, "
				+ "SUM(COALESCE(co_payment, 0)) AS bill_co_payment, "
				+ "SUM(COALESCE(rssb_payment, 0)) AS bill_rssb "
				+ "FROM " + BILL_ETL + " "
				+ "WHERE global_bill_id IN (:globalBillIds) "
				+ "AND " + billItemMonthPredicate("")
				+ "GROUP BY global_bill_id";
	}

	/** Insurance-report months of these vouchers that fall inside the selected window. */
	static String insuranceTotalsByGlobalBillIdsSql() {
		return "SELECT global_bill_id AS global_bill_id, "
				+ "SUM(COALESCE(total_100, 0)) AS insurance_total_100, "
				+ "SUM(COALESCE(total_patient, 0)) AS insurance_total_patient, "
				+ "SUM(COALESCE(total_insurance, 0)) AS insurance_total_insurance "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE global_bill_id IN (:globalBillIds) "
				+ "AND " + insurancePeriodMonthPredicate("")
				+ "GROUP BY global_bill_id";
	}

	/**
	 * Per-global-bill facts explaining Bill vs Insurance ETL differences. Source line rules mirror
	 * both ETLs: non-voided, non-DCP ({@code item_type <> 2}) lines with a {@code created_date}
	 * whose month is inside the selected window.
	 */
	static String mismatchDiagnosticsSql() {
		String sourceLines = "FROM moh_bill_consommation c "
				+ "JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id "
				+ "WHERE c.global_bill_id = gb.global_bill_id AND COALESCE(c.voided, 0) = 0 "
				+ "AND COALESCE(psb.voided, 0) = 0 AND COALESCE(psb.item_type, 1) <> 2 "
				+ "AND psb.created_date IS NOT NULL "
				+ "AND " + createdDateMonthPredicate("psb.created_date");
		String lineAmount = "ROUND(COALESCE(psb.quantity, 1) * COALESCE(psb.unit_price, 0), 0)";
		String insuranceInWindow = "ie.global_bill_id = gb.global_bill_id AND "
				+ insurancePeriodMonthPredicate("ie.");
		return "SELECT gb.global_bill_id AS global_bill_id, gb.insurance_id AS insurance_id, "
				+ "(SELECT COUNT(*) FROM " + INSURANCE_ETL + " ie WHERE " + insuranceInWindow + ") "
				+ "AS insurance_rows, "
				+ "(SELECT SUM(COALESCE(ie.total_100, 0)) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE " + insuranceInWindow + ") AS insurance_total_all, "
				+ "(SELECT SUM(COALESCE(ie.total_100, 0)) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id "
				+ "AND (ie.report_period_month < DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "OR ie.report_period_month > DATE(DATE_FORMAT(:endDate, '%Y-%m-01')))) AS insurance_total_outside, "
				+ "(SELECT MAX(ie.insurance_rate) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE " + insuranceInWindow + ") AS insurance_rate, "
				+ "(SELECT MAX(ie.insurance_flat_fee) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE " + insuranceInWindow + ") AS insurance_flat_fee, "
				+ "(SELECT MAX(ie.etl_loaded_at) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id) AS insurance_loaded_at, "
				+ "(SELECT MAX(be.etl_loaded_at) FROM " + BILL_ETL + " be "
				+ "WHERE be.global_bill_id = gb.global_bill_id) AS bill_loaded_at, "
				+ "(SELECT SUM(" + lineAmount + ") " + sourceLines + ") AS source_total, "
				+ "(SELECT SUM(" + lineAmount + ") " + sourceLines
				+ "AND psb.created_date < :etlStartDate) AS source_total_before_etl_start, "
				+ "(SELECT COUNT(*) " + sourceLines + "AND psb.quantity IS NULL) AS items_without_quantity, "
				+ "(SELECT MAX(GREATEST(psb.created_date, COALESCE(psb.voided_date, psb.created_date))) "
				+ "FROM moh_bill_consommation c "
				+ "JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id "
				+ "WHERE c.global_bill_id = gb.global_bill_id) AS source_last_change "
				+ "FROM moh_bill_global_bill gb WHERE gb.global_bill_id IN (:globalBillIds)";
	}

	private static String billWhereSql(boolean filterInsuranceId, boolean filterGroup, boolean filterAllowedIds) {
		StringBuilder sql = new StringBuilder();
		sql.append("WHERE ").append(billItemMonthPredicate(""));
		if (filterGroup) {
			sql.append("AND ").append(InsuranceGroupSql.memberOf("insurance_id"));
		} else if (filterInsuranceId) {
			sql.append("AND insurance_id = :insuranceId ");
		}
		if (filterAllowedIds) {
			sql.append("AND insurance_id IN (:allowedInsuranceIds) ");
		}
		return sql.toString();
	}

	/** Same item-date month window as {@link BillReportEtlSql}. */
	static String billItemMonthPredicate(String alias) {
		String column = alias + "item_date";
		return column + " IS NOT NULL "
				+ "AND " + createdDateMonthPredicate(column);
	}

	static String insurancePeriodMonthPredicate(String alias) {
		String column = alias + "report_period_month";
		return column + " >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "AND " + column + " <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) ";
	}

	static String createdDateMonthPredicate(String column) {
		return "DATE(DATE_FORMAT(" + column + ", '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "AND DATE(DATE_FORMAT(" + column + ", '%Y-%m-01')) <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) ";
	}
}
