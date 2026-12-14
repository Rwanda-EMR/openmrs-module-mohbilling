package org.openmrs.module.mohbilling.db.hibernate;

/**
 * Native SQL for voucher-level Bill Report vs Insurance Report comparison used by reconciliation.
 */
final class ReconciliationBillSummarySql {

	private static final String BILL_ETL = "moh_bill_bill_report_etl";
	private static final String INSURANCE_ETL = "moh_bill_insurance_report_etl";

	private ReconciliationBillSummarySql() {
	}

	static String countSql(boolean filterInsuranceId, boolean filterCategory) {
		return countSql(filterInsuranceId, filterCategory, false);
	}

	static String countSql(boolean filterInsuranceId, boolean filterCategory, boolean filterAllowedIds) {
		return "SELECT COUNT(DISTINCT global_bill_id) FROM " + BILL_ETL + " "
				+ billWhereSql(filterInsuranceId, filterCategory, filterAllowedIds);
	}

	static String pageSql(boolean filterInsuranceId, boolean filterCategory) {
		return pageSql(filterInsuranceId, filterCategory, false);
	}

	static String pageSql(boolean filterInsuranceId, boolean filterCategory, boolean filterAllowedIds) {
		String windowIds = globalBillIdsInWindowSql(filterInsuranceId, filterCategory, filterAllowedIds);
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
				+ billWhereSql(filterInsuranceId, filterCategory, filterAllowedIds)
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
				+ "GROUP BY global_bill_id"
				+ ") full_bill ON full_bill.global_bill_id = bill.global_bill_id "
				+ "LEFT JOIN ("
				+ "SELECT global_bill_id, "
				+ "SUM(COALESCE(total_100, 0)) AS insurance_total_100, "
				+ "SUM(COALESCE(total_patient, 0)) AS insurance_total_patient, "
				+ "SUM(COALESCE(total_insurance, 0)) AS insurance_total_insurance "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE global_bill_id IN (" + windowIds + ") "
				+ "GROUP BY global_bill_id"
				+ ") ins ON ins.global_bill_id = bill.global_bill_id "
				+ "LEFT JOIN moh_bill_global_bill gb ON gb.global_bill_id = bill.global_bill_id "
				+ "ORDER BY bill.admission_date ASC, bill.global_bill_id ASC";
	}

	static String dashboardBillTotalsSql() {
		return "SELECT insurance_id AS insurance_id, MAX(insurance_name) AS insurance_name, "
				+ "SUM(COALESCE(total_invoice, 0)) AS total_amount "
				+ "FROM " + BILL_ETL + " "
				+ "WHERE item_date IS NOT NULL "
				+ "AND DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "AND DATE(DATE_FORMAT(item_date, '%Y-%m-01')) <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) "
				+ "GROUP BY insurance_id";
	}

	static String dashboardInsuranceTotalsSql() {
		return "SELECT insurance_id AS insurance_id, MAX(insurance_name) AS insurance_name, "
				+ "SUM(COALESCE(total_100, 0)) AS total_amount "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "AND report_period_month <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) "
				+ "GROUP BY insurance_id";
	}

	static String recoveryLockedIdsSql() {
		return "SELECT global_bill_id FROM moh_bill_global_bill "
				+ "WHERE global_bill_id IN (:globalBillIds) AND COALESCE(recovery_locked, 0) <> 0";
	}

	/** Every bill-report line of these vouchers, including months outside the selected window. */
	static String billTotalsByGlobalBillIdsSql() {
		return "SELECT global_bill_id AS global_bill_id, "
				+ "SUM(COALESCE(total_invoice, 0)) AS bill_total_100, "
				+ "SUM(COALESCE(co_payment, 0)) AS bill_co_payment, "
				+ "SUM(COALESCE(rssb_payment, 0)) AS bill_rssb "
				+ "FROM " + BILL_ETL + " "
				+ "WHERE global_bill_id IN (:globalBillIds) "
				+ "GROUP BY global_bill_id";
	}

	/** Every insurance-report month of these vouchers, including months outside the selected window. */
	static String insuranceTotalsByGlobalBillIdsSql() {
		return "SELECT global_bill_id AS global_bill_id, "
				+ "SUM(COALESCE(total_100, 0)) AS insurance_total_100, "
				+ "SUM(COALESCE(total_patient, 0)) AS insurance_total_patient, "
				+ "SUM(COALESCE(total_insurance, 0)) AS insurance_total_insurance "
				+ "FROM " + INSURANCE_ETL + " "
				+ "WHERE global_bill_id IN (:globalBillIds) "
				+ "GROUP BY global_bill_id";
	}

	private static String globalBillIdsInWindowSql(boolean filterInsuranceId, boolean filterCategory,
			boolean filterAllowedIds) {
		return "SELECT DISTINCT global_bill_id FROM " + BILL_ETL + " "
				+ billWhereSql(filterInsuranceId, filterCategory, filterAllowedIds)
				+ "AND global_bill_id IS NOT NULL";
	}

	/**
	 * Per-global-bill facts explaining Bill vs Insurance ETL differences. Source line rules mirror
	 * both ETLs: non-voided, non-DCP ({@code item_type <> 2}) lines with a {@code created_date}.
	 */
	static String mismatchDiagnosticsSql() {
		String sourceLines = "FROM moh_bill_consommation c "
				+ "JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id "
				+ "WHERE c.global_bill_id = gb.global_bill_id AND COALESCE(c.voided, 0) = 0 "
				+ "AND COALESCE(psb.voided, 0) = 0 AND COALESCE(psb.item_type, 1) <> 2 "
				+ "AND psb.created_date IS NOT NULL ";
		String lineAmount = "ROUND(COALESCE(psb.quantity, 1) * COALESCE(psb.unit_price, 0), 0)";
		return "SELECT gb.global_bill_id AS global_bill_id, gb.insurance_id AS insurance_id, "
				+ "(SELECT COUNT(*) FROM " + INSURANCE_ETL + " ie WHERE ie.global_bill_id = gb.global_bill_id) "
				+ "AS insurance_rows, "
				+ "(SELECT SUM(COALESCE(ie.total_100, 0)) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id) AS insurance_total_all, "
				+ "(SELECT SUM(COALESCE(ie.total_100, 0)) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id "
				+ "AND (ie.report_period_month < DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "OR ie.report_period_month > DATE(DATE_FORMAT(:endDate, '%Y-%m-01')))) AS insurance_total_outside, "
				+ "(SELECT MAX(ie.insurance_rate) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id) AS insurance_rate, "
				+ "(SELECT MAX(ie.insurance_flat_fee) FROM " + INSURANCE_ETL + " ie "
				+ "WHERE ie.global_bill_id = gb.global_bill_id) AS insurance_flat_fee, "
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

	private static String billWhereSql(boolean filterInsuranceId, boolean filterCategory, boolean filterAllowedIds) {
		StringBuilder sql = new StringBuilder();
		sql.append("WHERE item_date IS NOT NULL ")
				.append("AND DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) ")
				.append("AND DATE(DATE_FORMAT(item_date, '%Y-%m-01')) <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) ");
		if (filterCategory) {
			sql.append("AND LOWER(insurance_category) = LOWER(:insuranceCategory) ");
		} else if (filterInsuranceId) {
			sql.append("AND insurance_id = :insuranceId ");
		}
		if (filterAllowedIds) {
			sql.append("AND insurance_id IN (:allowedInsuranceIds) ");
		}
		return sql.toString();
	}
}
