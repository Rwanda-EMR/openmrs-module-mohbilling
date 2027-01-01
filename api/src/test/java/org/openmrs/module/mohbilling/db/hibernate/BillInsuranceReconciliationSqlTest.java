package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.BillInsuranceReconciliationItem;

public class BillInsuranceReconciliationSqlTest {

	@Test
	public void reconciliationSql_shouldCompareBothEtlTablesByGlobalBillId() {
		String sql = BillInsuranceReconciliationSql.reconciliationSql();

		Assert.assertTrue(sql.contains("moh_bill_bill_report_etl"));
		Assert.assertTrue(sql.contains("moh_bill_insurance_report_etl"));
		Assert.assertTrue(sql.contains("UNION ALL"));
		Assert.assertTrue(sql.contains(":startDate"));
		Assert.assertTrue(sql.contains(":endDate"));
		Assert.assertTrue(sql.contains("'Bill Report' AS appears_in"));
		Assert.assertTrue(sql.contains("'Insurance Report' AS appears_in"));
		Assert.assertTrue(sql.contains("Missing from Insurance Report (not closed)"));
		Assert.assertTrue(sql.contains("Missing from Bill Report"));
		Assert.assertTrue(sql.contains(":excludedInsuranceName"));
		Assert.assertTrue(sql.contains("admission_id"));
		Assert.assertTrue(sql.contains("COALESCE(gb.admission_id, bill.admission_id) AS admission_id"));
		Assert.assertTrue(sql.contains("gb.admission_id AS admission_id"));
		Assert.assertFalse(sql.contains("insurance_id ="));
		Assert.assertFalse(sql.contains("insurance_category"));
		Assert.assertTrue(sql.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(sql.contains("ins.report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertFalse(sql.contains("admission_date >= :startDate"));
		Assert.assertFalse(sql.contains("admission_date <= :endDate"));
	}

	@Test
	public void appearsInConstants_shouldMatchSqlLabels() {
		Assert.assertEquals("Bill Report", BillInsuranceReconciliationItem.APPEARS_IN_BILL_REPORT);
		Assert.assertEquals("Insurance Report", BillInsuranceReconciliationItem.APPEARS_IN_INSURANCE_REPORT);
	}
}
