package org.openmrs.module.mohbilling.businesslogic;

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

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Keeps Bill Report and Insurance Report ETL rows in sync after billing mutations.
 * <p>
 * Default mode {@code queue} records one dirty mark after the bill save commits. A background
 * task rebuilds that admission with the same report rules, so Save does not delete ETL rows.
 * Mode {@code inline} keeps the old synchronous rebuild. Mode {@code off} skips the per-save
 * refresh (the nightly ETL still runs).
 * <p>
 * Within one transaction, marks are deduped. Failures are logged and never fail the bill save.
 */
public final class ReportEtlSync {

	private static final Log log = LogFactory.getLog(ReportEtlSync.class);
	private static final ThreadLocal<Boolean> REFRESHING = new ThreadLocal<Boolean>();
	private static final ThreadLocal<Set<RefreshTarget>> PENDING = new ThreadLocal<Set<RefreshTarget>>();
	private static final long MODE_CACHE_MS = 15000L;
	private static volatile String cachedMode = null;
	private static volatile long cachedModeAt = 0L;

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

	/**
	 * Fills a missing admission or global-bill id from the other side. Zeros mean unknown.
	 */
	public static int[] resolveIds(BillingService billing, int admissionId, int globalBillId) {
		Integer admission = admissionId > 0 ? Integer.valueOf(admissionId) : null;
		Integer globalBill = globalBillId > 0 ? Integer.valueOf(globalBillId) : null;
		try {
			if (admission == null && globalBill != null && billing != null) {
				GlobalBill gb = billing.GetGlobalBill(globalBill);
				if (gb != null && gb.getAdmission() != null && gb.getAdmission().getAdmissionId() != null) {
					admission = gb.getAdmission().getAdmissionId();
				}
			}
			if (globalBill == null && admission != null && billing != null) {
				Admission loaded = billing.getPatientAdmission(admission);
				GlobalBill gb = loaded != null ? billing.getGlobalBillByAdmission(loaded) : null;
				if (gb != null && gb.getGlobalBillId() != null) {
					globalBill = gb.getGlobalBillId();
				}
			}
		} catch (Exception e) {
			log.warn("ReportEtlSync: could not resolve admission/global bill ids: " + e.getMessage());
		}
		return new int[] { admission == null ? 0 : admission.intValue(),
				globalBill == null ? 0 : globalBill.intValue() };
	}

	/**
	 * @return {@code queue}, {@code inline}, or {@code off}
	 */
	public static String normalizeSyncMode(String raw) {
		if (raw == null) {
			return "queue";
		}
		String mode = raw.trim().toLowerCase();
		if ("inline".equals(mode) || "off".equals(mode) || "queue".equals(mode)) {
			return mode;
		}
		return "queue";
	}

	/**
	 * Seconds to wait after the last save before a rebuild. Clamped so a burst of edits
	 * collapses into one rebuild without leaving reports stale for long.
	 */
	public static int clampDebounceSeconds(String raw) {
		int value = 15;
		if (raw != null && raw.trim().length() > 0) {
			try {
				value = Integer.parseInt(raw.trim());
			} catch (NumberFormatException ignored) {
				value = 15;
			}
		}
		if (value < 5) {
			return 5;
		}
		if (value > 120) {
			return 120;
		}
		return value;
	}

	/** Delay before retrying a failed rebuild. Grows with attempts and caps at 10 minutes. */
	public static int failureBackoffSeconds(int attempts) {
		int n = attempts < 1 ? 1 : attempts;
		long seconds = 15L * n;
		if (seconds > 600L) {
			return 600;
		}
		return (int) seconds;
	}

	static void queue(Integer admissionId, Integer globalBillId) {
		if (admissionId == null && globalBillId == null) {
			return;
		}
		if ("off".equals(currentMode())) {
			return;
		}
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			dispatch(admissionId, globalBillId);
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
						dispatch(target.admissionId, target.globalBillId);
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

	private static void dispatch(Integer admissionId, Integer globalBillId) {
		String mode = currentMode();
		if ("off".equals(mode)) {
			return;
		}
		if ("inline".equals(mode)) {
			refresh(admissionId, globalBillId);
			return;
		}
		enqueue(admissionId, globalBillId);
	}

	private static void enqueue(Integer admissionId, Integer globalBillId) {
		try {
			AdministrationService admin = Context.getAdministrationService();
			int debounce = clampDebounceSeconds(admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_SYNC_DEBOUNCE_SECONDS,
					BillingConstants.DEFAULT_ETL_SYNC_DEBOUNCE_SECONDS));
			Context.getService(BillingService.class).enqueueReportEtlDirty(admissionId, globalBillId, debounce);
			log.debug("ReportEtlSync: queued ETL refresh admissionId=" + admissionId
					+ " globalBillId=" + globalBillId + " debounceSeconds=" + debounce);
		} catch (Exception e) {
			log.warn("ReportEtlSync: could not queue ETL refresh admissionId=" + admissionId
					+ " globalBillId=" + globalBillId + ": " + e.getMessage(), e);
		}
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
			int[] ids = resolveIds(billing, admissionId == null ? 0 : admissionId.intValue(),
					globalBillId == null ? 0 : globalBillId.intValue());
			if (ids[0] > 0) {
				try {
					int n = billing.refreshBillReportEtlForAdmission(ids[0]);
					log.debug("ReportEtlSync: Bill ETL refreshed admissionId=" + ids[0] + " rows=" + n);
				} catch (Exception e) {
					log.warn("ReportEtlSync: Bill ETL refresh failed admissionId=" + ids[0] + ": "
							+ e.getMessage(), e);
				}
			}
			if (ids[1] > 0) {
				try {
					InsuranceReportEtlSettings settings = InsuranceReportEtlSettings.load(
							Context.getAdministrationService());
					int n = billing.refreshInsuranceReportEtlForGlobalBill(ids[1],
							settings.getImagingServiceIds(), settings.getProcedureServiceIds(),
							settings.getEtlStartDate());
					log.debug("ReportEtlSync: Insurance ETL refreshed globalBillId=" + ids[1] + " rows=" + n);
				} catch (Exception e) {
					log.warn("ReportEtlSync: Insurance ETL refresh failed globalBillId=" + ids[1] + ": "
							+ e.getMessage(), e);
				}
			}
		} catch (Exception e) {
			log.warn("ReportEtlSync: refresh skipped: " + e.getMessage(), e);
		} finally {
			REFRESHING.remove();
		}
	}

	private static String currentMode() {
		long now = System.currentTimeMillis();
		String cached = cachedMode;
		if (cached != null && now - cachedModeAt < MODE_CACHE_MS) {
			return cached;
		}
		String mode = "queue";
		try {
			mode = normalizeSyncMode(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_SYNC_MODE, BillingConstants.DEFAULT_ETL_SYNC_MODE));
		} catch (Exception e) {
			log.debug("ReportEtlSync: using queue mode (" + e.getMessage() + ")");
		}
		cachedMode = mode;
		cachedModeAt = now;
		return mode;
	}

	static void clearModeCacheForTests() {
		cachedMode = null;
		cachedModeAt = 0L;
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
