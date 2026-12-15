package org.openmrs.module.mohbilling.service;

import org.openmrs.api.OpenmrsService;
import org.openmrs.module.mohbilling.businesslogic.InsuranceFilterOptions;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceSummaryRow;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * The RHIP insurance summary: for a period of admission, the closed global bills of each insurance with their total,
 * patient due and insurance due, as the bill report computes them.  An insurer's verifier only sees the insurances
 * linked to their account.
 */
public interface InsuranceSummaryService extends OpenmrsService {

	String PRIVILEGE_VIEW_VOUCHERS = "Billing RHIP Voucher - View Submission Page";

	String PRIVILEGE_BILLING_ADMIN = "Billing Configuration - View Billing Admin";

	/**
	 * The summary of a period
	 */
	class Summary {
		private final List<InsuranceSummaryRow> rows;
		private final InsuranceSummaryRow total;
		private final List<InsuranceFilterOptions.Option> insuranceOptions;
		private final boolean limited;
		private final boolean billReportAvailable;

		public Summary(List<InsuranceSummaryRow> rows, InsuranceSummaryRow total, List<InsuranceFilterOptions.Option> insuranceOptions,
		        boolean limited, boolean billReportAvailable) {
			this.rows = rows;
			this.total = total;
			this.insuranceOptions = insuranceOptions;
			this.limited = limited;
			this.billReportAvailable = billReportAvailable;
		}

		public List<InsuranceSummaryRow> getRows() {
			return rows;
		}

		public InsuranceSummaryRow getTotal() {
			return total;
		}

		/**
		 * @return what the user can choose from: MUTUELLE, then every other insurance they can see
		 */
		public List<InsuranceFilterOptions.Option> getInsuranceOptions() {
			return insuranceOptions;
		}

		/**
		 * @return true if the user only sees some insurances
		 */
		public boolean isLimited() {
			return limited;
		}

		/**
		 * @return true if the bill report data could be read to compare with the vouchers
		 */
		public boolean isBillReportAvailable() {
			return billReportAvailable;
		}

		/**
		 * @return the number of insurances whose vouchers don't add up to the bill report
		 */
		public int getBillReportDifferences() {
			int ret = 0;
			for (InsuranceSummaryRow row : rows) {
				if (row.getBillReportTotal() != null && !row.isMatchingBillReport()) {
					ret++;
				}
			}
			return ret;
		}
	}

	/**
	 * @return true if the current user can see the summary: the same users as the RHIP voucher page
	 */
	boolean canView();

	/**
	 * @return the insurances the current user can see, by name
	 */
	@Transactional(readOnly = true)
	List<Insurance> getInsuranceOptions();

	/**
	 * @return what the current user can choose from: MUTUELLE for every insurance of that category, then every other
	 * insurance they can see
	 */
	@Transactional(readOnly = true)
	List<InsuranceFilterOptions.Option> getFilterOptions();

	/**
	 * @param start the first day of admission, from its start
	 * @param end the last day of admission, to its end
	 * @param filterValue the choice of insurance: an insurance id, category:MUTUELLE, or null for all those the user
	 * can see
	 */
	@Transactional(readOnly = true)
	Summary getSummary(Date start, Date end, String filterValue);
}
