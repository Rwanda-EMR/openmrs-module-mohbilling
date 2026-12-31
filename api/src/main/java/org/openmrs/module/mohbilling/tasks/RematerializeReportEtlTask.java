package org.openmrs.module.mohbilling.tasks;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.businesslogic.ReportEtlGate;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.scheduler.TaskDefinition;
import org.openmrs.scheduler.tasks.AbstractTask;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One-shot rematerialization of selected Bill Report admissions and/or Insurance Report global
 * bills. Configure IDs via global properties, then Start this task from the OpenMRS scheduler
 * (no module reload / Tomcat restart required once this class is already deployed).
 * <p>
 * After each run (success, idle, or failure) the task stops itself in the scheduler so it does not
 * keep repeating. Watch Tomcat logs for lines starting with {@code RematerializeReportEtlTask:}.
 * <p>
 * Global properties:
 * <ul>
 * <li>{@link BillingConstants#GLOBAL_PROPERTY_ETL_REMATERIALIZE_ADMISSION_IDS}</li>
 * <li>{@link BillingConstants#GLOBAL_PROPERTY_ETL_REMATERIALIZE_GLOBAL_BILL_IDS}</li>
 * <li>{@link BillingConstants#GLOBAL_PROPERTY_ETL_REMATERIALIZE_STATUS}</li>
 * <li>{@link BillingConstants#GLOBAL_PROPERTY_ETL_REMATERIALIZE_CLEAR_AFTER_RUN}</li>
 * </ul>
 */
public class RematerializeReportEtlTask extends AbstractTask {

	private static final Log log = LogFactory.getLog(RematerializeReportEtlTask.class);
	private static final String TASK_NAME = "mohbilling.etl.rematerialize.task";
	private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

	@Override
	public void execute() {
		if (!RUNNING.compareAndSet(false, true)) {
			log.warn("RematerializeReportEtlTask: SKIPPED already running (concurrent Start ignored)");
			status("SKIPPED already running");
			return;
		}
		boolean stopScheduler = true;
		boolean gateHeld = false;
		long startedMs = System.currentTimeMillis();
		try {
			AdministrationService admin = Context.getAdministrationService();
			BillingService billing = Context.getService(BillingService.class);

			String rawAdmissions = admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_ADMISSION_IDS, "");
			String rawGlobalBills = admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_GLOBAL_BILL_IDS, "");
			List<Integer> admissionIds = parseIds(rawAdmissions);
			List<Integer> globalBillIds = parseIds(rawGlobalBills);

			log.info("RematerializeReportEtlTask: KICKOFF rawAdmissionIds=[" + rawAdmissions
					+ "] rawGlobalBillIds=[" + rawGlobalBills + "] parsed admissions=" + admissionIds
					+ " globalBills=" + globalBillIds);

			if (admissionIds.isEmpty() && globalBillIds.isEmpty()) {
				log.info("RematerializeReportEtlTask: IDLE — no IDs configured; stopping scheduler task");
				status("IDLE no admissionIds/globalBillIds configured");
				return;
			}

			if (!ReportEtlGate.tryAcquire("rematerialize", 30_000L)) {
				status("SKIPPED another report ETL is running");
				log.warn("RematerializeReportEtlTask: SKIPPED, another report rebuild holds the gate");
				return;
			}
			gateHeld = true;
			status("RUNNING admissions=" + admissionIds.size() + " globalBills=" + globalBillIds.size());
			log.info("RematerializeReportEtlTask: RUNNING admissions=" + admissionIds.size()
					+ " globalBills=" + globalBillIds.size());

			String imaging = normalizeServiceIds(admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_IMAGING_SERVICES, "7,23"));
			String procedures = normalizeServiceIds(admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_PROCEDURE_SERVICES,
					"8,9,11,12,13,16,18,21"));
			// Prefer tokens already recorded on the loaded insurance ETL configuration.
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
			log.info("RematerializeReportEtlTask: insurance ETL params imaging=[" + imaging
					+ "] procedures=[" + procedures + "] etlStart="
					+ new SimpleDateFormat("yyyy-MM-dd").format(etlStart));

			StringBuilder sb = new StringBuilder();
			int billOk = 0;
			int billErr = 0;
			int insOk = 0;
			int insErr = 0;

			for (Integer admissionId : admissionIds) {
				long t0 = System.currentTimeMillis();
				try {
					log.info("RematerializeReportEtlTask: Bill refresh START admissionId=" + admissionId);
					int n = billing.refreshBillReportEtlForAdmission(admissionId);
					sb.append("billAdm=").append(admissionId).append(":").append(n).append(" ");
					billOk++;
					log.info("RematerializeReportEtlTask: Bill refresh OK admissionId=" + admissionId
							+ " rows=" + n + " elapsedMs=" + (System.currentTimeMillis() - t0));
				} catch (Exception e) {
					billErr++;
					sb.append("billAdm=").append(admissionId).append(":ERR ");
					log.error("RematerializeReportEtlTask: Bill rematerialize FAILED admissionId="
							+ admissionId, e);
				}
			}
			for (Integer globalBillId : globalBillIds) {
				long t0 = System.currentTimeMillis();
				try {
					log.info("RematerializeReportEtlTask: Insurance refresh START globalBillId="
							+ globalBillId);
					int n = billing.refreshInsuranceReportEtlForGlobalBill(globalBillId, imaging, procedures,
							etlStart);
					sb.append("insGb=").append(globalBillId).append(":").append(n).append(" ");
					insOk++;
					log.info("RematerializeReportEtlTask: Insurance refresh OK globalBillId=" + globalBillId
							+ " rows=" + n + " elapsedMs=" + (System.currentTimeMillis() - t0));
				} catch (Exception e) {
					insErr++;
					sb.append("insGb=").append(globalBillId).append(":ERR ");
					log.error("RematerializeReportEtlTask: Insurance rematerialize FAILED globalBillId="
							+ globalBillId, e);
				}
			}

			boolean clear = shouldClearAfterRun(admin.getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_CLEAR_AFTER_RUN, "true"));
			if (clear && billErr == 0 && insErr == 0) {
				admin.setGlobalProperty(BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_ADMISSION_IDS, "");
				admin.setGlobalProperty(BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_GLOBAL_BILL_IDS, "");
				log.info("RematerializeReportEtlTask: cleared rematerialize ID global properties after success");
			} else if (billErr > 0 || insErr > 0) {
				log.warn("RematerializeReportEtlTask: keeping ID lists (billErr=" + billErr + " insErr="
						+ insErr + " clearAfterRun=" + clear + ")");
			}

			String summary = "DONE billOk=" + billOk + " billErr=" + billErr + " insOk=" + insOk + " insErr="
					+ insErr + " " + sb.toString().trim();
			status(summary);
			log.info("RematerializeReportEtlTask: " + summary + " totalElapsedMs="
					+ (System.currentTimeMillis() - startedMs));
		} catch (Exception e) {
			log.error("RematerializeReportEtlTask: FAILED after "
					+ (System.currentTimeMillis() - startedMs) + "ms", e);
			status("FAILED " + e.getClass().getSimpleName() + ": " + e.getMessage());
		} finally {
			if (gateHeld) {
				ReportEtlGate.release();
			}
			RUNNING.set(false);
			if (stopScheduler) {
				stopSelf();
			}
		}
	}

	/**
	 * Marks the one-shot task stopped after the run. Does <b>not</b> call
	 * {@code SchedulerService.shutdownTask} from inside {@link #execute()}: that nulls
	 * {@code Task.taskDefinition} while OpenMRS {@code TimerSchedulerTask} is still saving
	 * last-execution time, which produces
	 * {@code Unable to save the last execution time for task. Task.taskDefinition is null}.
	 * <p>
	 * The task is registered with {@code repeatInterval=0} (true one-shot). We flip
	 * {@code started}/{@code start_on_startup} off in memory and in DB so the Scheduler UI
	 * shows Stopped after Start.
	 */
	private void stopSelf() {
		log.info("RematerializeReportEtlTask: marking scheduler task stopped name=" + TASK_NAME);
		try {
			TaskDefinition local = getTaskDefinition();
			if (local != null) {
				local.setStarted(false);
				local.setStartOnStartup(false);
				if (local.getRepeatInterval() == null || local.getRepeatInterval() != 0L) {
					local.setRepeatInterval(0L);
				}
				log.info("RematerializeReportEtlTask: in-memory TaskDefinition started=false "
						+ "startOnStartup=false repeatInterval=0");
			} else {
				log.warn("RematerializeReportEtlTask: getTaskDefinition() was null during stopSelf");
			}
		} catch (Exception e) {
			log.warn("RematerializeReportEtlTask: could not update in-memory TaskDefinition", e);
		}
		try {
			Context.getAdministrationService().executeSQL(
					"UPDATE scheduler_task_config SET started=0, start_on_startup=0, repeat_interval=0, "
							+ "date_changed=NOW() WHERE name='" + TASK_NAME + "'",
					false);
			log.info("RematerializeReportEtlTask: DB scheduler_task_config marked stopped for "
					+ TASK_NAME);
		} catch (Exception e) {
			log.warn("RematerializeReportEtlTask: could not mark " + TASK_NAME + " stopped in DB", e);
		}
	}

	private void status(String msg) {
		try {
			Context.getAdministrationService().setGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_REMATERIALIZE_STATUS, msg);
		} catch (Exception e) {
			log.warn("RematerializeReportEtlTask: could not write status GP: " + e.getMessage());
		}
		log.info("RematerializeReportEtlTask: status=" + msg);
	}

	static List<Integer> parseIds(String raw) {
		Set<Integer> ids = new LinkedHashSet<Integer>();
		if (StringUtils.isBlank(raw)) {
			return new ArrayList<Integer>(ids);
		}
		for (String part : raw.split("[,;\\s]+")) {
			if (StringUtils.isBlank(part)) {
				continue;
			}
			try {
				ids.add(Integer.valueOf(part.trim()));
			} catch (NumberFormatException ignored) {
				log.warn("Ignoring non-integer rematerialize id token: " + part);
			}
		}
		return new ArrayList<Integer>(ids);
	}

	static boolean shouldClearAfterRun(String raw) {
		if (StringUtils.isBlank(raw)) {
			return true;
		}
		String v = raw.trim().toLowerCase();
		return !(v.equals("false") || v.equals("0") || v.equals("no"));
	}

	static String normalizeServiceIds(String raw) {
		if (StringUtils.isBlank(raw)) {
			return "";
		}
		return raw.replace(" ", "");
	}

	static String tokenValue(String cfg, String key) {
		int i = cfg.indexOf(key);
		if (i < 0) {
			return null;
		}
		int start = i + key.length();
		int end = cfg.indexOf(';', start);
		if (end < 0) {
			end = cfg.length();
		}
		return normalizeServiceIds(cfg.substring(start, end));
	}

	static Date parseStartDate(String raw) {
		String value = StringUtils.isBlank(raw) ? BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE
				: raw.trim();
		try {
			return new SimpleDateFormat("yyyy-MM-dd").parse(value);
		} catch (ParseException e) {
			try {
				return new SimpleDateFormat("yyyy-MM-dd")
						.parse(BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE);
			} catch (ParseException ignored) {
				return new Date(0L);
			}
		}
	}
}
