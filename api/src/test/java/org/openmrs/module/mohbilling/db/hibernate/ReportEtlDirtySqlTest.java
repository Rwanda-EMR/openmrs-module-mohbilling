package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;

public class ReportEtlDirtySqlTest {

	@Test
	public void upsertSql_shouldPushReadyTimeAndBumpGeneration() {
		String sql = ReportEtlDirtySql.upsertSql();
		Assert.assertTrue(sql.contains("INSERT INTO moh_bill_etl_dirty"));
		Assert.assertTrue(sql.contains("ON DUPLICATE KEY UPDATE"));
		Assert.assertTrue(sql.contains("generation = generation + 1"));
		Assert.assertTrue(sql.contains(":readyAt"));
		Assert.assertTrue(sql.contains(":readyAtUpdate"));
		Assert.assertTrue(sql.contains("attempts = 0"));
	}

	@Test
	public void completeSql_shouldMatchGeneration() {
		String sql = ReportEtlDirtySql.completeSql();
		Assert.assertTrue(sql.contains("DELETE FROM moh_bill_etl_dirty"));
		Assert.assertTrue(sql.contains("generation = :generation"));
	}

	@Test
	public void claimSelectSql_shouldTakeTheOldestReadyRow() {
		String sql = ReportEtlDirtySql.claimSelectSql();
		Assert.assertTrue(sql.contains("ready_at <= NOW()"));
		Assert.assertTrue(sql.contains("ORDER BY ready_at"));
		Assert.assertTrue(sql.contains("LIMIT 1 FOR UPDATE"));
	}
}
