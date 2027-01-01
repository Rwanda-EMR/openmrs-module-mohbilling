package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;

public class ReconciliationBillSummarySqlTest {

	@Test
	public void pageSql_comparesTheSelectedItemMonthOnBothSides() {
		String sql = ReconciliationBillSummarySql.pageSql(false, false, false);
		int billFrom = sql.indexOf("SUM(COALESCE(total_invoice, 0)) AS bill_total_100");
		Assert.assertTrue(billFrom > 0);
		String billAggregate = sql.substring(billFrom, sql.indexOf(") full_bill ON"));
		Assert.assertTrue(billAggregate.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(billAggregate.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01'))"));
		Assert.assertFalse(billAggregate.contains("admission_date"));
		Assert.assertFalse(billAggregate.contains("discharge_date"));

		int insuranceFrom = sql.indexOf("FROM moh_bill_insurance_report_etl");
		Assert.assertTrue(insuranceFrom > 0);
		String insuranceAggregate = sql.substring(insuranceFrom, sql.indexOf(") ins ON"));
		Assert.assertTrue(insuranceAggregate.contains("report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(insuranceAggregate.contains("report_period_month <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains(
				"global_bill_id IN (SELECT DISTINCT global_bill_id FROM moh_bill_bill_report_etl"));
		Assert.assertTrue(ReconciliationBillSummarySql.insuranceTotalsByGlobalBillIdsSql().contains("total_patient"));
	}

	@Test
	public void voucherTotalsSql_filtersByItemDateMonthAndInsurancePeriodMonth() {
		String bill = ReconciliationBillSummarySql.billTotalsByGlobalBillIdsSql();
		Assert.assertTrue(bill.contains("global_bill_id IN (:globalBillIds)"));
		Assert.assertTrue(bill.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(bill.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01'))"));
		Assert.assertFalse(bill.contains("admission_date"));
		Assert.assertFalse(bill.contains("discharge_date"));

		String insurance = ReconciliationBillSummarySql.insuranceTotalsByGlobalBillIdsSql();
		Assert.assertTrue(insurance.contains("global_bill_id IN (:globalBillIds)"));
		Assert.assertTrue(insurance.contains("report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(insurance.contains("report_period_month <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01'))"));
	}

	@Test
	public void dashboardSql_usesTheSameItemMonthWindow() {
		String bill = ReconciliationBillSummarySql.dashboardBillTotalsSql();
		Assert.assertTrue(bill.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01'))"));
		Assert.assertFalse(bill.contains("admission_date >= :startDate"));

		String insurance = ReconciliationBillSummarySql.dashboardInsuranceTotalsSql();
		Assert.assertTrue(insurance.contains("report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
	}

	@Test
	public void globalBillSql_findsOneVoucherInAnyMonth() {
		String sql = ReconciliationBillSummarySql.globalBillSql();
		Assert.assertTrue(sql.contains("WHERE global_bill_id = :globalBillId AND global_bill_id IS NOT NULL"));
		Assert.assertFalse(sql.contains(":startDate"));
		Assert.assertFalse(sql.contains(":insuranceGroupId"));
		Assert.assertTrue(sql.contains("recovery_locked"));
	}

	@Test
	public void globalBillSqlInPeriod_keepsTheVoucherHeaderAndFiltersAmounts() {
		String sql = ReconciliationBillSummarySql.globalBillSqlInPeriod();
		Assert.assertTrue(sql.contains("WHERE global_bill_id = :globalBillId AND global_bill_id IS NOT NULL"));
		Assert.assertTrue(sql.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains("report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains("recovery_locked"));
	}

	@Test
	public void mismatchDiagnosticsSql_limitsSourceAndInsuranceTotalsToTheSelectedMonth() {
		String sql = ReconciliationBillSummarySql.mismatchDiagnosticsSql();
		Assert.assertTrue(sql.contains("DATE(DATE_FORMAT(psb.created_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains("ie.report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains(":etlStartDate"));
	}
}
