package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;

public class BillReportEtlSqlTest {

	@Test
	public void insertJdbcSql_shouldReplaceEveryBindWithAPlaceholder() {
		String sql = BillReportEtlSql.insertJdbcSql();
		Assert.assertFalse(sql.contains(":patientServiceBillId"));
		Assert.assertFalse(sql.contains(":admissionId"));
		Assert.assertFalse(sql.contains(":totalInvoice"));
		Assert.assertFalse(sql.contains(":transferValidity"));
		Assert.assertTrue(sql.contains("ON DUPLICATE KEY UPDATE"));
		Assert.assertTrue(sql.contains("etl_loaded_at = NOW()"));
		int placeholders = 0;
		for (int i = 0; i < sql.length(); i++) {
			if (sql.charAt(i) == '?') {
				placeholders++;
			}
		}
		Assert.assertEquals(46, placeholders);
	}

	@Test
	public void insertSql_shouldUpsertOnPatientServiceBillId() {
		String sql = BillReportEtlSql.insertSql();

		Assert.assertTrue(sql.contains("INSERT INTO moh_bill_bill_report_etl"));
		Assert.assertTrue(sql.contains("patient_service_bill_id"));
		Assert.assertTrue(sql.contains("primary_diagnosis"));
		Assert.assertTrue(sql.contains("item_date"));
		Assert.assertTrue(sql.contains(":itemDate"));
		Assert.assertTrue(sql.contains("visit_start_date"));
		Assert.assertTrue(sql.contains("visit_end_date"));
		Assert.assertTrue(sql.contains(":visitStartDate"));
		Assert.assertTrue(sql.contains(":visitEndDate"));
		Assert.assertTrue(sql.contains("payment_phone"));
		Assert.assertTrue(sql.contains(":paymentPhone"));
		Assert.assertTrue(sql.contains("transfer_available"));
		Assert.assertTrue(sql.contains("transfer_validity"));
		Assert.assertTrue(sql.contains("ON DUPLICATE KEY UPDATE"));
		Assert.assertTrue(sql.contains("etl_loaded_at = NOW()"));
	}

	@Test
	public void deleteByAdmissionIdRangeSql_shouldBoundAdmissionIds() {
		String sql = BillReportEtlSql.deleteByAdmissionIdRangeSql();

		Assert.assertTrue(sql.contains(":admissionIdFrom"));
		Assert.assertTrue(sql.contains(":admissionIdTo"));
	}

	@Test
	public void deleteByAdmissionDateSql_shouldBoundRefreshFrom() {
		Assert.assertTrue(BillReportEtlSql.deleteByAdmissionDateSql().contains(":refreshFrom"));
	}

	@Test
	public void reportSql_shouldFilterByItemDateMonthAndOptionalInsurance() {
		String byId = BillReportEtlSql.reportSql(true, false);
		Assert.assertTrue(byId.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01')) >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01'))"));
		Assert.assertTrue(byId.contains("insurance_id = :insuranceId"));
		Assert.assertFalse(byId.contains("admission_date >= :startDate"));
		Assert.assertFalse(byId.contains(":insuranceGroupId"));

		String byGroup = BillReportEtlSql.reportSql(false, true);
		Assert.assertTrue(byGroup.contains("AND insurance_id IN (SELECT rc_member.insurance_id "
				+ "FROM rc_insurance_group_member rc_member WHERE rc_member.rc_insurance_group_id = :insuranceGroupId "
				+ "AND rc_member.voided = 0)"));
		Assert.assertFalse(byGroup.contains("insurance_category) ="));
		Assert.assertFalse(byGroup.contains("insurance_id = :insuranceId"));

		String unfiltered = BillReportEtlSql.reportSql(false, false);
		Assert.assertFalse(unfiltered.contains("insurance_id = :insuranceId"));
		Assert.assertFalse(unfiltered.contains(":insuranceGroupId"));
	}

	@Test
	public void reportCountSql_shouldMirrorReportFilters() {
		String count = BillReportEtlSql.reportCountSql(true, false, true);
		Assert.assertTrue(count.contains("SELECT COUNT(*)"));
		Assert.assertTrue(count.contains("DATE(DATE_FORMAT(item_date, '%Y-%m-01'))"));
		Assert.assertTrue(count.contains("insurance_id = :insuranceId"));
		Assert.assertTrue(count.contains(":excludedInsuranceName"));
		Assert.assertFalse(count.contains("ORDER BY"));
	}

	@Test
	public void sourceAdmissionIdSql_shouldReadNonVoidedAdmissionsFromStartDate() {
		String min = BillReportEtlSql.sourceAdmissionIdSql(true);
		Assert.assertTrue(min.contains("MIN(admission_id)"));
		Assert.assertTrue(min.contains("moh_bill_admission"));
		Assert.assertTrue(min.contains("COALESCE(voided, 0) = 0"));
		Assert.assertTrue(min.contains("admission_date >= :startDate"));

		String max = BillReportEtlSql.sourceAdmissionIdSql(false);
		Assert.assertTrue(max.contains("MAX(admission_id)"));
		Assert.assertTrue(max.contains("admission_date >= :startDate"));
	}

	@Test
	public void deleteBeforeAdmissionDateSql_shouldBoundStartDate() {
		Assert.assertTrue(BillReportEtlSql.deleteBeforeAdmissionDateSql().contains(":startDate"));
	}

	@Test
	public void deleteOutsideInsuranceIdsSql_shouldBoundInsuranceIds() {
		Assert.assertTrue(BillReportEtlSql.deleteOutsideInsuranceIdsSql().contains("NOT IN (:insuranceIds)"));
		Assert.assertTrue(BillReportEtlSql.deleteByInsuranceIdsSql().contains("IN (:insuranceIds)"));
	}
}
