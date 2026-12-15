package org.openmrs.module.mohbilling.businesslogic;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.model.Consommation;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.PatientServiceBill;
import org.openmrs.module.mohbilling.service.BillingService;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Keeps Bill Report and Insurance Report ETL rows in sync after billing mutations.
 * <p>
 * Within a Spring transaction, refresh is queued once per admission/global bill and runs after
 * commit (so bulk line saves rematerialize once). Outside a transaction, refresh runs immediately.
 * Failures are logged and never fail the clinical/billing save.
 */
public final class ReportEtlSync {

	private static final Log log = LogFactory.getLog(ReportEtlSync.class);
	private static final ThreadLocal<Boolean> REFRESHING = new ThreadLocal<Boolean>();
	private static final ThreadLocal<Set<RefreshTarget>> PENDING = new ThreadLocal<Set<RefreshTarget>>();

	private ReportEtlSync() {
	}

	public static void refreshAfterGlobalBillSave(GlobalBill globalBill) {
		if (globalBill == null) {
			return;
		}
		Integer admissionId = globalBill.getAdmission() != null ? globalBill.getAdmission().getAdmissionId() : null;
		queue(admissionId, globalBill.getGlobalBillId());
	}

	public static void refreshAfterConsommationSave(Consommation consommation) {
		if (consommation == null) {
			return;
		}
		GlobalBill globalBill = consommation.getGlobalBill();
		Integer globalBillId = globalBill != null ? globalBill.getGlobalBillId() : null;
		Integer admissionId = null;
		if (globalBill != null && globalBill.getAdmission() != null) {
			admissionId = globalBill.getAdmission().getAdmissionId();
		}
		queue(admissionId, globalBillId);
	}

	public static void refreshAfterBilledItemSave(PatientServiceBill item) {
		if (item == null || item.getConsommation() == null) {
			return;
		}
		refreshAfterConsommationSave(item.getConsommation());
	}

	static void queue(Integer admissionId, Integer globalBillId) {
		if (admissionId == null && globalBillId == null) {
			return;
		}
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			refresh(admissionId, globalBillId);
			return;
		}
		Set<RefreshTarget> pending = PENDING.get();
		if (pending == null) {
			pending = new LinkedHashSet<RefreshTarget>();
			PENDING.set(pending);
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
				@Override
				public void afterCommit() {
					Set<RefreshTarget> targets = PENDING.get();
					PENDING.remove();
					if (targets == null) {
						return;
					}
					for (RefreshTarget target : targets) {
						refresh(target.admissionId, target.globalBillId);
					}
				}

				@Override
				public void afterCompletion(int status) {
					if (status != STATUS_COMMITTED) {
						PENDING.remove();
					}
				}
			});
		}
		pending.add(new RefreshTarget(admissionId, globalBillId));
	}

	public static void refresh(Integer admissionId, Integer globalBillId) {
		if (admissionId == null && globalBillId == null) {
			return;
		}
		if (Boolean.TRUE.equals(REFRESHING.get())) {
			return;
		}
		REFRESHING.set(Boolean.TRUE);
		try {
			BillingService billing = Context.getService(BillingService.class);
			AdministrationService admin = Context.getAdministrationService();

			if (admissionId == null && globalBillId != null) {
				GlobalBill gb = billing.GetGlobalBill(globalBillId);
				if (gb != null && gb.getAdmission() != null) {
					admissionId = gb.getAdmission().getAdmissionId();
				}
			}
			if (globalBillId == null && admissionId != null) {
				Admission admission = billing.getPatientAdmission(admissionId);
				GlobalBill gb = admission != null ? billing.getGlobalBillByAdmission(admission) : null;
				if (gb != null) {
					globalBillId = gb.getGlobalBillId();
				}
			}

			if (admissionId != null) {
				try {
					int n = billing.refreshBillReportEtlForAdmission(admissionId);
					log.debug("ReportEtlSync: Bill ETL refreshed admissionId=" + admissionId + " rows=" + n);
				} catch (Exception e) {
					log.warn("ReportEtlSync: Bill ETL refresh failed admissionId=" + admissionId + ": "
							+ e.getMessage(), e);
				}
			}
			if (globalBillId != null) {
				try {
					String imaging = normalizeServiceIds(admin.getGlobalProperty(
							BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_IMAGING_SERVICES, "7,23"));
					String procedures = normalizeServiceIds(admin.getGlobalProperty(
							BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_PROCEDURE_SERVICES,
							"8,9,11,12,13,16,18,21"));
					String cfg = admin.getGlobalProperty(
							BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_LOADED_SERVICE_CONFIGURATION, "");
					if (StringUtils.isNotBlank(cfg)) {
						String fromCfgImaging = tokenValue(cfg, "IMAGING=");
						String fromCfgProcedures = tokenValue(cfg, "PROCEDURES=");
						if (StringUtils.isNotBlank(fromCfgImaging)) {
							imaging = fromCfgImaging;
						}
						if (StringUtils.isNotBlank(fromCfgProcedures)) {
							procedures = fromCfgProcedures;
						}
					}
					Date etlStart = parseStartDate(admin.getGlobalProperty(
							BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_START_DATE,
							BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE));
					int n = billing.refreshInsuranceReportEtlForGlobalBill(globalBillId, imaging, procedures,
							etlStart);
					log.debug("ReportEtlSync: Insurance ETL refreshed globalBillId=" + globalBillId + " rows=" + n);
				} catch (Exception e) {
					log.warn("ReportEtlSync: Insurance ETL refresh failed globalBillId=" + globalBillId + ": "
							+ e.getMessage(), e);
				}
			}
		} catch (Exception e) {
			log.warn("ReportEtlSync: refresh skipped: " + e.getMessage(), e);
		} finally {
			REFRESHING.remove();
		}
	}

	private static String normalizeServiceIds(String raw) {
		if (StringUtils.isBlank(raw)) {
			return "";
		}
		return raw.replace(" ", "");
	}

	private static String tokenValue(String cfg, String token) {
		int idx = cfg.indexOf(token);
		if (idx < 0) {
			return null;
		}
		int start = idx + token.length();
		int end = cfg.indexOf(';', start);
		if (end < 0) {
			end = cfg.length();
		}
		return StringUtils.trimToNull(cfg.substring(start, end));
	}

	private static Date parseStartDate(String raw) {
		if (StringUtils.isBlank(raw)) {
			raw = BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE;
		}
		try {
			return new SimpleDateFormat("yyyy-MM-dd").parse(raw.trim());
		} catch (ParseException e) {
			try {
				return new SimpleDateFormat("yyyy-MM-dd").parse(
						BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE);
			} catch (ParseException ignored) {
				return new Date(0L);
			}
		}
	}

	private static final class RefreshTarget {
		private final Integer admissionId;
		private final Integer globalBillId;

		private RefreshTarget(Integer admissionId, Integer globalBillId) {
			this.admissionId = admissionId;
			this.globalBillId = globalBillId;
		}

		@Override
		public boolean equals(Object o) {
			if (this == o) {
				return true;
			}
			if (!(o instanceof RefreshTarget)) {
				return false;
			}
			RefreshTarget other = (RefreshTarget) o;
			return eq(admissionId, other.admissionId) && eq(globalBillId, other.globalBillId);
		}

		@Override
		public int hashCode() {
			int result = admissionId != null ? admissionId.hashCode() : 0;
			result = 31 * result + (globalBillId != null ? globalBillId.hashCode() : 0);
			return result;
		}

		private static boolean eq(Integer a, Integer b) {
			return a == null ? b == null : a.equals(b);
		}
	}
}
