package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;

public class ReconciliationBillSummarySqlTest {

	@Test
	public void pageSql_comparesTheWholeVoucherAcrossMonths() {
		String sql = ReconciliationBillSummarySql.pageSql(false, false, false);
		int insuranceFrom = sql.indexOf("FROM moh_bill_insurance_report_etl");
		Assert.assertTrue(insuranceFrom > 0);
		String insuranceAggregate = sql.substring(insuranceFrom, sql.indexOf(") ins ON"));
		Assert.assertTrue(insuranceAggregate.startsWith(
				"FROM moh_bill_insurance_report_etl WHERE global_bill_id IN ("));
		Assert.assertTrue(sql.contains(
				"global_bill_id IN (SELECT DISTINCT global_bill_id FROM moh_bill_bill_report_etl"));
		Assert.assertFalse(ReconciliationBillSummarySql.billTotalsByGlobalBillIdsSql().contains("admission_date"));
		Assert.assertTrue(ReconciliationBillSummarySql.insuranceTotalsByGlobalBillIdsSql().contains("total_patient"));
	}

	@Test
	public void globalBillSql_findsOneVoucherInAnyMonth() {
		String sql = ReconciliationBillSummarySql.globalBillSql();
		Assert.assertTrue(sql.contains("WHERE global_bill_id = :globalBillId AND global_bill_id IS NOT NULL"));
		Assert.assertFalse(sql.contains(":startDate"));
		Assert.assertFalse(sql.contains(":insuranceGroupId"));
		Assert.assertTrue(sql.contains("recovery_locked"));
	}
}
