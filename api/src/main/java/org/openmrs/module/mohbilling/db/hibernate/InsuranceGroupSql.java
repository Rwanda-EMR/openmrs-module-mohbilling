package org.openmrs.module.mohbilling.db.hibernate;

/**
 * Report filter for a Recovery insurance group ({@code rc_insurance_group}); binds {@code :insuranceGroupId}.
 */
final class InsuranceGroupSql {

	static final String PARAM = "insuranceGroupId";

	private InsuranceGroupSql() {
	}

	static String memberOf(String insuranceIdColumn) {
		return insuranceIdColumn + " IN (SELECT rc_member.insurance_id FROM rc_insurance_group_member rc_member "
				+ "WHERE rc_member.rc_insurance_group_id = :" + PARAM + " AND rc_member.voided = 0) ";
	}
}
