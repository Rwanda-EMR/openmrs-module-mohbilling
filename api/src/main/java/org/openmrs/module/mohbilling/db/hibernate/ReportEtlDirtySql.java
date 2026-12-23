package org.openmrs.module.mohbilling.db.hibernate;

/**
 * Queue of admissions/global bills whose Bill and Insurance report rows need a rebuild.
 * One row per id pair. Re-queue bumps {@code generation} so an in-flight rebuild cannot drop a newer save.
 */
final class ReportEtlDirtySql {

	static final String TABLE = "moh_bill_etl_dirty";

	private ReportEtlDirtySql() {
	}

	static String deleteAdmissionOnlySql() {
		return "DELETE FROM " + TABLE + " WHERE admission_id = :admissionId AND global_bill_id = 0";
	}

	static String deleteGlobalBillOnlySql() {
		return "DELETE FROM " + TABLE + " WHERE global_bill_id = :globalBillId AND admission_id = 0";
	}

	static String upsertSql() {
		return "INSERT INTO " + TABLE + " ("
				+ "admission_id, global_bill_id, queued_at, ready_at, generation, attempts, last_error"
				+ ") VALUES ("
				+ ":admissionId, :globalBillId, :queuedAt, :readyAt, 1, 0, NULL"
				+ ") ON DUPLICATE KEY UPDATE "
				+ "queued_at = :queuedAtUpdate, "
				+ "ready_at = :readyAtUpdate, "
				+ "generation = generation + 1, "
				+ "attempts = 0, "
				+ "last_error = NULL";
	}

	static String claimSelectSql() {
		return "SELECT admission_id, global_bill_id, generation, attempts FROM " + TABLE
				+ " WHERE ready_at <= NOW() "
				+ "ORDER BY ready_at, admission_id, global_bill_id "
				+ "LIMIT 1 FOR UPDATE";
	}

	static String leaseSql() {
		return "UPDATE " + TABLE + " SET ready_at = TIMESTAMPADD(SECOND, :leaseSeconds, NOW()) "
				+ "WHERE admission_id = :admissionId AND global_bill_id = :globalBillId "
				+ "AND generation = :generation";
	}

	static String completeSql() {
		return "DELETE FROM " + TABLE
				+ " WHERE admission_id = :admissionId AND global_bill_id = :globalBillId "
				+ "AND generation = :generation";
	}

	static String postponeSql() {
		return "UPDATE " + TABLE + " SET attempts = attempts + 1, "
				+ "ready_at = TIMESTAMPADD(SECOND, :backoffSeconds, NOW()), "
				+ "last_error = :lastError "
				+ "WHERE admission_id = :admissionId AND global_bill_id = :globalBillId "
				+ "AND generation = :generation";
	}
}
