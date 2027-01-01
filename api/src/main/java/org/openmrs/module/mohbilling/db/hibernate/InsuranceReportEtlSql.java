package org.openmrs.module.mohbilling.db.hibernate;

/**
 * Native SQL used to materialize the insurance report from MoH Billing tables.
 * <p>
 * Cross-month bills (items created after the admission month) are stored as one ETL row per
 * calendar month of {@code psb.created_date}, with report-only admission/closing dates and
 * month-filtered amounts. Source billing tables are never updated.
 */
final class InsuranceReportEtlSql {

	private static final String TABLE = "moh_bill_insurance_report_etl";
	private static final String CATEGORY = "UPPER(TRIM(COALESCE(hs.name, sc.name, fsp.category, 'AUTRES')))";
	/**
	 * First day of the item-created calendar month (report period key).
	 * Only {@code psb.created_date} — items without created_date are excluded from amounts.
	 */
	private static final String PERIOD_MONTH = "DATE(DATE_FORMAT(psb.created_date, '%Y-%m-01'))";
	private static final String PERIOD_MONTH_UNBOUNDED = PERIOD_MONTH;

	private InsuranceReportEtlSql() {
	}

	static String deleteSql(boolean bounded) {
		if (!bounded) {
			return "DELETE FROM " + TABLE;
		}
		// Narrow window only (used for rare full-window clears). Prefer per-global-bill delete.
		// Do not use report_period_month >= month-start(refreshFrom): that wipes a whole month of
		// ETL while incremental rebuild only reloads recently closed/created bills.
		return "DELETE FROM " + TABLE + " WHERE closing_date >= :refreshFrom "
				+ "OR admission_date >= :refreshFrom";
	}

	static String deleteByGlobalBillIdRangeSql() {
		return "DELETE FROM " + TABLE
				+ " WHERE global_bill_id >= :globalBillIdFrom AND global_bill_id <= :globalBillIdTo";
	}

	static String deleteByGlobalBillIdSql() {
		return "DELETE FROM " + TABLE + " WHERE global_bill_id = :globalBillId";
	}

	static String latestClosingDateSql() {
		return "SELECT MAX(closing_date) FROM " + TABLE;
	}

	static String sourceGlobalBillIdSql(boolean minimum) {
		// Include open GBs with billable lines from the ETL start floor onward (Aug 2026 by default).
		return "SELECT " + (minimum ? "MIN" : "MAX") + "(gb.global_bill_id) FROM moh_bill_global_bill gb "
				+ "JOIN moh_bill_admission admission ON admission.admission_id = gb.admission_id "
				+ "WHERE COALESCE(gb.voided, 0) = 0 AND COALESCE(admission.voided, 0) = 0 AND EXISTS ("
				+ "SELECT 1 FROM moh_bill_consommation c "
				+ "JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id "
				+ "WHERE c.global_bill_id = gb.global_bill_id AND COALESCE(c.voided, 0) = 0 "
				+ "AND COALESCE(psb.voided, 0) = 0 AND COALESCE(psb.item_type, 1) <> 2 "
				+ "AND psb.created_date IS NOT NULL "
				+ "AND (admission.admission_date >= :etlStartDate OR gb.closing_date >= :etlStartDate "
				+ "OR psb.created_date >= :etlStartDate))";
	}

	/**
	 * Distinct source global bills to rematerialize. Optional id range and/or refresh window.
	 * <p>
	 * Incremental ({@code dateBounded}) candidates include:
	 * <ul>
	 * <li>GBs with non-voided non-DCP lines whose {@code closing_date} or {@code created_date}
	 * is on/after {@code :refreshFrom}</li>
	 * <li>GBs with lines {@code voided} on/after {@code :refreshFrom} — so void corrections
	 * (e.g. RPM not-billable) rematerialize even when the bill closed earlier</li>
	 * </ul>
	 * Always floored by {@code :etlStartDate}. Insurance ETL materializes all insurers (no
	 * allow/deny list — that is Bill Report ETL only).
	 */
	static String listSourceGlobalBillIdsSql(boolean idBounded, boolean dateBounded) {
		StringBuilder sql = new StringBuilder();
		sql.append("SELECT DISTINCT gb.global_bill_id FROM moh_bill_global_bill gb ")
				.append("JOIN moh_bill_admission admission ON admission.admission_id = gb.admission_id ")
				.append("WHERE COALESCE(gb.voided, 0) = 0 AND COALESCE(admission.voided, 0) = 0 ")
				.append("AND EXISTS (")
				.append("SELECT 1 FROM moh_bill_consommation c ")
				.append("JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id ")
				.append("WHERE c.global_bill_id = gb.global_bill_id AND COALESCE(c.voided, 0) = 0 ");
		if (dateBounded) {
			sql.append("AND (")
					.append("(COALESCE(psb.voided, 0) = 0 AND COALESCE(psb.item_type, 1) <> 2 ")
					.append("AND psb.created_date IS NOT NULL ")
					.append("AND (admission.admission_date >= :etlStartDate OR gb.closing_date >= :etlStartDate ")
					.append("OR psb.created_date >= :etlStartDate) ")
					.append("AND (gb.closing_date >= :refreshFrom OR psb.created_date >= :refreshFrom)) ")
					.append("OR ")
					.append("(COALESCE(psb.voided, 0) = 1 AND psb.voided_date IS NOT NULL ")
					.append("AND psb.voided_date >= DATE(:refreshFrom) ")
					.append("AND (admission.admission_date >= :etlStartDate OR gb.closing_date >= :etlStartDate ")
					.append("OR psb.created_date >= :etlStartDate OR psb.voided_date >= DATE(:etlStartDate)))")
					.append(") ");
		} else {
			sql.append("AND COALESCE(psb.voided, 0) = 0 AND COALESCE(psb.item_type, 1) <> 2 ")
					.append("AND psb.created_date IS NOT NULL ")
					.append("AND (admission.admission_date >= :etlStartDate OR gb.closing_date >= :etlStartDate ")
					.append("OR psb.created_date >= :etlStartDate) ");
		}
		sql.append(") ");
		if (idBounded) {
			sql.append("AND gb.global_bill_id >= :globalBillIdFrom ")
					.append("AND gb.global_bill_id <= :globalBillIdTo ");
		}
		sql.append("ORDER BY gb.global_bill_id ASC");
		return sql.toString();
	}

	/** Removes ETL rows that cannot appear in extracts from the configured start floor onward. */
	static String deleteBeforeEtlStartDateSql() {
		return "DELETE FROM " + TABLE + " WHERE (admission_date IS NOT NULL AND admission_date < :etlStartDate) "
				+ "OR (report_period_month IS NOT NULL AND report_period_month < :etlStartDate)";
	}

	/**
	 * Extract query for the Insurance Report UI/Excel download.
	 * <p>
	 * When {@code filterByGroup} is true, includes every active member of the Recovery insurance group
	 * {@code :insuranceGroupId} (same grouping as Bill Report). The group takes precedence over the id filter.
	 */
	static String reportSql(boolean filterByInsurance) {
		return reportSql(filterByInsurance, false);
	}

	static String reportSql(boolean filterByInsuranceId, boolean filterByGroup) {
		return reportSql(filterByInsuranceId, filterByGroup, false);
	}

	/** Distinct global bills matching the report filters (paging total). */
	static String reportGlobalBillCountSql(boolean filterByInsuranceId, boolean filterByGroup) {
		return reportGlobalBillCountSql(filterByInsuranceId, filterByGroup, false);
	}

	static String reportGlobalBillCountSql(boolean filterByInsuranceId, boolean filterByGroup,
			boolean filterAllowedIds) {
		return "SELECT COUNT(DISTINCT report_etl.global_bill_id) FROM " + TABLE + " report_etl WHERE "
				+ insurancePredicate("report_etl", filterByInsuranceId, filterByGroup, filterAllowedIds)
				+ reportPeriodMonthPredicate("report_etl");
	}

	/**
	 * Period filter on {@code report_period_month} (first day of the item {@code created_date} month),
	 * so Bill Report {@code item_date} month and Insurance period month stay comparable.
	 */
	private static String reportPeriodMonthPredicate(String alias) {
		return alias + ".report_period_month >= DATE(DATE_FORMAT(:startDate, '%Y-%m-01')) "
				+ "AND " + alias + ".report_period_month <= DATE(DATE_FORMAT(:endDate, '%Y-%m-01')) ";
	}

	/**
	 * When {@code pagedByGlobalBill} is true, only rows of one page of global bills are returned
	 * ({@code :pageLimit} bills from {@code :pageOffset}), so every month slice of a bill stays together.
	 */
	static String reportSql(boolean filterByInsuranceId, boolean filterByGroup, boolean pagedByGlobalBill) {
		return reportSql(filterByInsuranceId, filterByGroup, pagedByGlobalBill, false);
	}

	static String reportSql(boolean filterByInsuranceId, boolean filterByGroup, boolean pagedByGlobalBill,
			boolean filterAllowedIds) {
		String insurancePredicate = insurancePredicate("report_etl", filterByInsuranceId, filterByGroup,
				filterAllowedIds);
		String pagePredicate = "";
		if (pagedByGlobalBill) {
			pagePredicate = "AND report_etl.global_bill_id IN (SELECT page_ids.global_bill_id FROM ("
					+ "SELECT page_etl.global_bill_id FROM " + TABLE + " page_etl WHERE "
					+ insurancePredicate("page_etl", filterByInsuranceId, filterByGroup, filterAllowedIds)
					+ reportPeriodMonthPredicate("page_etl")
					+ "GROUP BY page_etl.global_bill_id "
					+ "ORDER BY MIN(page_etl.closing_date), page_etl.global_bill_id "
					+ "LIMIT :pageLimit OFFSET :pageOffset) page_ids) ";
		}
		return reportSelectSql(insurancePredicate + reportPeriodMonthPredicate("report_etl") + pagePredicate);
	}

	/** Every month slice of one voucher ({@code :globalBillId}), same columns as {@link #reportSql}. */
	static String reportByGlobalBillSql() {
		return reportByGlobalBillSql(false);
	}

	/**
	 * One voucher's Insurance Report rows. When {@code filterPeriod} is true, only
	 * {@code report_period_month} values inside {@code :startDate}..{@code :endDate} are returned.
	 */
	static String reportByGlobalBillSql(boolean filterPeriod) {
		String where = "report_etl.global_bill_id = :globalBillId ";
		if (filterPeriod) {
			where += "AND " + reportPeriodMonthPredicate("report_etl");
		}
		return reportSelectSql(where);
	}

	private static String reportSelectSql(String where) {
		return "SELECT report_etl.admission_date, report_etl.closing_date, report_etl.beneficiary_name, "
					+ "report_etl.household_head_name, report_etl.family_code, report_etl.beneficiary_level, "
					+ "report_etl.card_number, report_etl.company_name, report_etl.insurance_name, "
					+ "report_etl.age, report_etl.birth_date, report_etl.gender, "
					+ "report_etl.primary_identifier, report_etl.doctor_name, "
					+ "report_etl.insurance_id, report_etl.global_bill_id, report_etl.global_bill_identifier, "
					+ "report_etl.insurance_rate, report_etl.insurance_flat_fee, "
					+ "report_etl.medicaments AS MEDICAMENTS, report_etl.consultation AS CONSULTATION, "
					+ "report_etl.hospitalisation AS HOSPITALISATION, report_etl.laboratoire AS LABORATOIRE, "
					+ "report_etl.consommables AS CONSOMMABLES, report_etl.ambulance AS AMBULANCE, "
					+ "report_etl.oxygenotherapie AS OXYGENOTHERAPIE, report_etl.autres AS AUTRES, "
					+ "report_etl.formalites_administratives AS `FORMALITES ADMINISTRATIVES`, "
					+ "report_etl.imaging AS IMAGING, report_etl.procedures AS `PROCED.`, report_etl.total_100, "
					+ "report_etl.total_insurance, report_etl.total_patient FROM " + TABLE + " report_etl "
					+ "WHERE " + where
					+ "ORDER BY report_etl.closing_date, report_etl.global_bill_id, report_etl.report_period_month";
	}

	private static String insurancePredicate(String alias, boolean filterByInsuranceId, boolean filterByGroup,
			boolean filterAllowedIds) {
		StringBuilder predicate = new StringBuilder();
		if (filterByGroup) {
			predicate.append(InsuranceGroupSql.memberOf(alias + ".insurance_id")).append("AND ");
		} else if (filterByInsuranceId) {
			predicate.append(alias).append(".insurance_id = :insuranceId AND ");
		}
		if (filterAllowedIds) {
			predicate.append(alias).append(".insurance_id IN (:allowedInsuranceIds) AND ");
		}
		return predicate.toString();
	}

	static String insertSql(boolean bounded) {
		return insertSql(bounded, false);
	}

	static String insertByGlobalBillIdRangeSql() {
		return insertSql(false, true);
	}

	private static String insertSql(boolean dateBounded, boolean globalBillIdBounded) {
		// Same rules as Bill Report cross-month dates (created_date only; null-created items are skipped):
		// - same calendar month as real admission → real admission / real closing (open → max created)
		// - current calendar month slice → real closing when present, else last created in month
		// - any other (past cross-month) slice → min/max created in that month (never gb.closing_date —
		//   that would stamp the wrong month onto the report row)
		String reportClosingDate = "CASE "
				+ "WHEN DATE_FORMAT(admission.admission_date, '%Y-%m') = DATE_FORMAT(amounts.report_period_month, '%Y-%m') "
				+ "THEN COALESCE(gb.closing_date, amounts.max_created) "
				+ "WHEN DATE_FORMAT(amounts.report_period_month, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m') "
				+ "THEN COALESCE(gb.closing_date, amounts.max_created) "
				+ "ELSE amounts.max_created END";
		String reportAdmissionDate = "CASE "
				+ "WHEN DATE_FORMAT(admission.admission_date, '%Y-%m') = DATE_FORMAT(amounts.report_period_month, '%Y-%m') "
				+ "THEN admission.admission_date "
				+ "ELSE amounts.min_created END";
		String totalInsurance = "CASE WHEN COALESCE(ir.flatFee, 0) > 0 "
				+ "THEN GREATEST(amounts.total_100 - ir.flatFee, 0) "
				+ "ELSE COALESCE(amounts.rate_share, 0) END";
		StringBuilder sql = new StringBuilder();
		sql.append("INSERT INTO ").append(TABLE).append(" (")
				.append("global_bill_id, report_period_month, insurance_id, patient_id, admission_date, closing_date, beneficiary_name, ")
				.append("household_head_name, family_code, beneficiary_level, card_number, company_name, insurance_name, age, ")
				.append("birth_date, gender, primary_identifier, doctor_name, global_bill_identifier, insurance_rate, insurance_flat_fee, ")
				.append("medicaments, consultation, hospitalisation, laboratoire, consommables, ambulance, ")
				.append("oxygenotherapie, autres, formalites_administratives, imaging, procedures, total_100, ")
				.append("total_insurance, total_patient, etl_loaded_at) ")
				.append("SELECT gb.global_bill_id, amounts.report_period_month, gb.insurance_id, b.patient_id, ")
				.append(reportAdmissionDate).append(", ").append(reportClosingDate).append(", ")
					.append(personNameExpression("patient_name"))
					.append(", NULLIF(TRIM(b.owner_name), ''), NULLIF(TRIM(b.owner_code), ''), ")
				.append("b.level, COALESCE(NULLIF(TRIM(policy.insurance_card_no), ''), NULLIF(TRIM(b.policy_id_number), '')), ")
				.append("NULLIF(TRIM(b.company), ''), insurance.name, ")
				.append("TIMESTAMPDIFF(YEAR, person.birthdate, DATE(COALESCE((").append(reportClosingDate)
				.append("), amounts.max_created, CURDATE()))), ")
				.append("person.birthdate, person.gender, primary_identifier.identifier, ")
				.append("COALESCE(NULLIF(").append(personNameExpression("closing_user_name"))
				.append(", ''), closing_user.username), gb.bill_identifier, ")
				.append("COALESCE(ir.rate, 0), COALESCE(ir.flatFee, 0), amounts.medicaments, amounts.consultation, ")
				.append("amounts.hospitalisation, amounts.laboratoire, amounts.consommables, amounts.ambulance, ")
				.append("amounts.oxygenotherapie, amounts.autres, amounts.formalites_administratives, amounts.imaging, ")
				.append("amounts.procedures, amounts.total_100, ").append(totalInsurance).append(", ")
				.append("amounts.total_100 - (").append(totalInsurance).append("), NOW() ")
				.append("FROM moh_bill_global_bill gb ")
				.append("JOIN moh_bill_admission admission ON admission.admission_id = gb.admission_id ")
				.append("JOIN moh_bill_beneficiary b ON b.beneficiary_id = (")
				.append("SELECT MIN(c.beneficiary_id) FROM moh_bill_consommation c ")
				.append("WHERE c.global_bill_id = gb.global_bill_id AND COALESCE(c.voided, 0) = 0) ")
				.append("JOIN moh_bill_insurance_policy policy ON policy.insurance_policy_id = b.insurance_policy_id ")
				.append("JOIN moh_bill_insurance insurance ON insurance.insurance_id = gb.insurance_id ")
				.append("JOIN person person ON person.person_id = b.patient_id ")
				.append(selectedPersonNameJoin("patient_name", "b.patient_id"))
				.append("LEFT JOIN patient_identifier primary_identifier ON primary_identifier.patient_identifier_id = (")
				.append("SELECT pi.patient_identifier_id FROM patient_identifier pi ")
				.append("WHERE pi.patient_id = b.patient_id AND pi.identifier_type = :primaryIdentifierTypeId ")
				.append("AND COALESCE(pi.voided, 0) = 0 ")
				.append("ORDER BY pi.preferred DESC, pi.patient_identifier_id DESC LIMIT 1) ")
				.append("LEFT JOIN users closing_user ON closing_user.user_id = gb.closed_by ")
				.append(selectedPersonNameJoin("closing_user_name", "closing_user.person_id"))
				.append("JOIN (").append(amountsSql(dateBounded, globalBillIdBounded))
				.append(") amounts ON amounts.global_bill_id = gb.global_bill_id ")
				.append("LEFT JOIN moh_bill_insurance_rate ir ON ir.insurance_rate_id = (")
				.append("SELECT ir2.insurance_rate_id FROM moh_bill_insurance_rate ir2 ")
				.append("WHERE ir2.insurance_id = gb.insurance_id AND ir2.start_date <= DATE(COALESCE((")
				.append(reportClosingDate).append("), amounts.max_created, CURDATE())) ")
				.append("ORDER BY ir2.start_date DESC, ir2.insurance_rate_id DESC LIMIT 1) ")
				.append("WHERE COALESCE(gb.voided, 0) = 0 AND COALESCE(admission.voided, 0) = 0 ");
		if (dateBounded) {
			sql.append("AND (gb.closing_date >= :refreshFrom OR amounts.max_created >= :refreshFrom "
					+ "OR amounts.report_period_month >= DATE(DATE_FORMAT(:refreshFrom, '%Y-%m-01'))) ");
		}
		if (globalBillIdBounded) {
			sql.append("AND gb.global_bill_id >= :globalBillIdFrom ")
					.append("AND gb.global_bill_id <= :globalBillIdTo ");
		}
		sql.append("ON DUPLICATE KEY UPDATE ")
				.append(updateAssignments());
		return sql.toString();
	}

	private static String amountsSql(boolean dateBounded, boolean globalBillIdBounded) {
		String lines = classifiedLinesSql(dateBounded, globalBillIdBounded);
		String closingDate = "CASE "
				+ "WHEN DATE_FORMAT(lined.admission_date, '%Y-%m') = DATE_FORMAT(lined.report_period_month, '%Y-%m') "
				+ "THEN COALESCE(lined.closing_date, bounds.max_created) "
				+ "WHEN DATE_FORMAT(lined.report_period_month, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m') "
				+ "THEN COALESCE(lined.closing_date, bounds.max_created) "
				+ "ELSE bounds.max_created END";
		StringBuilder sql = new StringBuilder();
		sql.append("SELECT lined.global_bill_id, lined.report_period_month, ")
				.append("MIN(lined.item_created) AS min_created, ")
				.append("MAX(lined.item_created) AS max_created, ")
				.append(categorySum("medicaments", "MEDICAMENTS")).append(", ")
				.append(categorySum("consultation", "CONSULTATION")).append(", ")
				.append(categorySum("hospitalisation", "HOSPITALISATION")).append(", ")
				.append(categorySum("laboratoire", "LABORATOIRE")).append(", ")
				.append(categorySum("consommables", "CONSOMMABLES")).append(", ")
				.append(categorySum("ambulance", "AMBULANCE")).append(", ")
				.append(categorySum("oxygenotherapie", "OXYGENOTHERAPIE")).append(", ")
				.append(categorySum("autres", "AUTRES")).append(", ")
				.append(categorySum("formalites_administratives", "FORMALITES ADMINISTRATIVES")).append(", ")
				.append(categorySum("imaging", "IMAGING")).append(", ")
				.append(categorySum("procedures", "PROCEDURES")).append(", ")
				.append("SUM(lined.amount) AS total_100, ")
				// Cast rate to DECIMAL: moh_bill_insurance_rate.rate is FLOAT; amount*rate/100 in
				// floating point can ROUND down (e.g. 2905*90/100 → 2614.499… → 2614) while Bill
				// Report BigDecimal line shares stay at 2615 — leaving a permanent ±1 RWF gap that
				// Refresh ETL rebuilds but never clears.
				.append("SUM(ROUND(lined.amount * CAST(COALESCE(period_rate.rate, 0) AS DECIMAL(12, 4)) / 100, 0)) AS rate_share ")
				.append("FROM (").append(lines).append(") lined ")
				.append("JOIN (SELECT global_bill_id, report_period_month, ")
				.append("MIN(item_created) AS min_created, MAX(item_created) AS max_created FROM (")
				.append(lines).append(") bounds_src ")
				.append("GROUP BY global_bill_id, report_period_month) bounds ")
				.append("ON bounds.global_bill_id = lined.global_bill_id ")
				.append("AND bounds.report_period_month = lined.report_period_month ")
				.append("LEFT JOIN moh_bill_insurance_rate period_rate ON period_rate.insurance_rate_id = (")
				.append("SELECT ir2.insurance_rate_id FROM moh_bill_insurance_rate ir2 ")
				.append("WHERE ir2.insurance_id = lined.insurance_id AND ir2.start_date <= DATE(")
				.append(closingDate).append(") ")
				.append("ORDER BY ir2.start_date DESC, ir2.insurance_rate_id DESC LIMIT 1) ")
				.append("GROUP BY lined.global_bill_id, lined.report_period_month");
		return sql.toString();
	}

	private static String classifiedLinesSql(boolean dateBounded, boolean globalBillIdBounded) {
		String periodExpr = dateBounded ? PERIOD_MONTH : PERIOD_MONTH_UNBOUNDED;
		String globalBill = dateBounded ? "filtered_gb" : "gb_for_period";
		StringBuilder sql = new StringBuilder();
		sql.append("SELECT c.global_bill_id, ")
				.append(globalBill).append(".insurance_id AS insurance_id, ")
				.append(globalBill).append(".closing_date AS closing_date, ")
				.append("admission.admission_date AS admission_date, ")
				.append("psb.created_date AS item_created, ")
				.append(periodExpr).append(" AS report_period_month, ")
				.append("ROUND(COALESCE(psb.quantity, 1) * COALESCE(psb.unit_price, 0), 0) AS amount, ")
				.append(reportCategorySql()).append(" AS report_category ")
				.append("FROM moh_bill_consommation c ")
				.append("JOIN moh_bill_global_bill ").append(globalBill)
				.append(" ON ").append(globalBill).append(".global_bill_id = c.global_bill_id ")
				.append("JOIN moh_bill_admission admission ON admission.admission_id = ")
				.append(globalBill).append(".admission_id ")
				.append("JOIN moh_bill_patient_service_bill psb ON psb.consommation_id = c.consommation_id ")
				.append("LEFT JOIN moh_bill_hop_service hs ON hs.service_id = psb.service_id ")
				.append("LEFT JOIN moh_bill_billable_service bs ON bs.billable_service_id = psb.billable_service_id ")
				.append("LEFT JOIN moh_bill_service_category sc ON sc.service_category_id = bs.service_category_id ")
				.append("LEFT JOIN moh_bill_facility_service_price fsp ON fsp.facility_service_price_id = bs.facility_service_price_id ")
				.append("WHERE COALESCE(c.voided, 0) = 0 AND COALESCE(psb.voided, 0) = 0 ")
				.append("AND COALESCE(psb.item_type, 1) <> 2 ")
				.append("AND psb.created_date IS NOT NULL ")
				.append("AND COALESCE(").append(globalBill).append(".voided, 0) = 0 ")
				.append("AND psb.created_date >= :etlStartDate ");
		if (dateBounded) {
			sql.append("AND (filtered_gb.closing_date >= :refreshFrom OR psb.created_date >= :refreshFrom) ");
		}
		if (globalBillIdBounded) {
			sql.append("AND c.global_bill_id >= :globalBillIdFrom ")
					.append("AND c.global_bill_id <= :globalBillIdTo ");
		}
		return sql.toString();
	}

	private static String reportCategorySql() {
		return "CASE "
				+ "WHEN FIND_IN_SET(CAST(psb.service_id AS CHAR), :imagingServiceIds) > 0 THEN 'IMAGING' "
				+ "WHEN FIND_IN_SET(CAST(psb.service_id AS CHAR), :procedureServiceIds) > 0 THEN 'PROCEDURES' "
				+ "WHEN " + CATEGORY + " IN ('MEDICAMENTS', 'MEDICAMENT', 'MEDIC', 'PHARMACY') THEN 'MEDICAMENTS' "
				+ "WHEN " + CATEGORY + " IN ('CONSULTATION', 'CONSULT') THEN 'CONSULTATION' "
				+ "WHEN " + CATEGORY + " IN ('HOSPITALISATION', 'HOSPITAL', 'HOSPITALIZATION') THEN 'HOSPITALISATION' "
				+ "WHEN " + CATEGORY + " IN ('LABORATOIRE', 'LABO', 'LABORATORY') THEN 'LABORATOIRE' "
				+ "WHEN " + CATEGORY + " IN ('CONSOMMABLES', 'CONSOM') THEN 'CONSOMMABLES' "
				+ "WHEN " + CATEGORY + " = 'AMBULANCE' THEN 'AMBULANCE' "
				+ "WHEN " + CATEGORY + " IN ('OXYGENOTHERAPIE', 'OXYGENO') THEN 'OXYGENOTHERAPIE' "
				+ "WHEN " + CATEGORY + " IN ('FORMALITES ADMINISTRATIVES', 'ADMINISTRATION') "
				+ "THEN 'FORMALITES ADMINISTRATIVES' "
				+ "ELSE 'AUTRES' END";
	}

	private static String selectedPersonNameJoin(String alias, String personIdExpression) {
		return "LEFT JOIN person_name " + alias + " ON " + alias + ".person_name_id = ("
				+ "SELECT pn.person_name_id FROM person_name pn WHERE pn.person_id = " + personIdExpression + " "
				+ "AND COALESCE(pn.voided, 0) = 0 ORDER BY pn.preferred DESC, pn.person_name_id DESC LIMIT 1) ";
	}

	private static String personNameExpression(String alias) {
		return "TRIM(CONCAT_WS(' ', NULLIF(" + alias + ".given_name, ''), NULLIF(" + alias
				+ ".middle_name, ''), NULLIF(" + alias + ".family_name, '')))";
	}

	private static String categorySum(String alias, String reportCategory) {
		return "SUM(CASE WHEN lined.report_category = '" + reportCategory
				+ "' THEN lined.amount ELSE 0 END) AS " + alias;
	}

	private static String updateAssignments() {
		String[] columns = {
				"insurance_id", "patient_id", "admission_date", "closing_date", "beneficiary_name",
				"household_head_name", "family_code", "beneficiary_level", "card_number", "company_name",
				"insurance_name", "age", "birth_date", "gender", "primary_identifier", "doctor_name",
				"global_bill_identifier", "insurance_rate",
				"insurance_flat_fee", "medicaments", "consultation", "hospitalisation", "laboratoire",
				"consommables", "ambulance", "oxygenotherapie", "autres", "formalites_administratives",
				"imaging", "procedures", "total_100", "total_insurance", "total_patient", "etl_loaded_at"
		};
		StringBuilder assignments = new StringBuilder();
		for (String column : columns) {
			if (assignments.length() > 0) {
				assignments.append(", ");
			}
			assignments.append(column).append(" = VALUES(").append(column).append(")");
		}
		return assignments.toString();
	}
}
