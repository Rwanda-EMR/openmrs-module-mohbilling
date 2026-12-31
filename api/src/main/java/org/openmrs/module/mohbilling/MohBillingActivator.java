/**
 * The contents of this file are subject to the OpenMRS Public License
 * Version 1.0 (the "License"); you may not use this file except in
 * compliance with the License. You may obtain a copy of the License at
 * http://license.openmrs.org
 *
 * Software distributed under the License is distributed on an "AS IS"
 * basis, WITHOUT WARRANTY OF ANY KIND, either express or implied. See the
 * License for the specific language governing rights and limitations
 * under the License.
 *
 * Copyright (C) OpenMRS, LLC.  All Rights Reserved.
 */
package org.openmrs.module.mohbilling;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import java.util.List;

import org.hibernate.SessionFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.BaseModuleActivator;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.irembo.util.IremboHttpLogWriter;
import org.openmrs.module.mohbilling.tasks.AutoPayZeroBillTask;
import org.openmrs.module.mohbilling.tasks.BillReportEtlTask;
import org.openmrs.module.mohbilling.tasks.CashierReportEtlTask;
import org.openmrs.module.mohbilling.tasks.InsuranceReportEtlTask;
import org.openmrs.module.mohbilling.tasks.IremboCheckerForwardTask;
import org.openmrs.module.mohbilling.tasks.IremboReconciliationTask;
import org.openmrs.module.mohbilling.tasks.RefreshApprovalRequiredProductsTask;
import org.openmrs.module.mohbilling.tasks.RematerializeReportEtlTask;
import org.openmrs.module.mohbilling.tasks.ReportEtlDirtyDrainTask;
import org.openmrs.module.mohbilling.irembo.util.IremboPayLogUtil;
import org.openmrs.scheduler.SchedulerException;
import org.openmrs.scheduler.SchedulerService;
import org.openmrs.scheduler.TaskDefinition;

import java.util.Calendar;
import java.util.Date;

/**
 * This class contains the logic that is run every time this module is either
 * started or shutdown
 */
public class MohBillingActivator extends BaseModuleActivator {

	private static final String IREMBO_TASK_NAME = "mohbilling.irembopay.reconciliation.task";
	private static final String IREMBO_CHECKER_TASK_NAME = "mohbilling.iremboChecker.forward.task";
	private static final long IREMBO_CHECKER_INTERVAL_SECONDS = 300L;
	private static final String AUTOPAY_ZERO_BILL_TASK_NAME = "mohbilling.autopay.zerobill.task";
	private static final String APPROVAL_REQUIRED_TASK_NAME = "mohbilling.approvalRequired.refresh.task";
	static final String APPROVAL_REQUIRED_INTERVAL_HOURS = "mohbilling.approvalRequired.refreshIntervalHours";
	private static final String INSURANCE_REPORT_ETL_TASK_NAME = "mohbilling.insurance.report.etl.task";
	private static final long DEFAULT_INSURANCE_REPORT_ETL_INTERVAL_SECONDS = 86400L;
	private static final String DEFAULT_INSURANCE_REPORT_ETL_START_TIME = "01:00";
	private static final String CASHIER_REPORT_ETL_TASK_NAME = "mohbilling.cashier.report.etl.task";
	private static final long DEFAULT_CASHIER_REPORT_ETL_INTERVAL_SECONDS = 43200L;
	private static final String DEFAULT_CASHIER_REPORT_ETL_START_TIME = "07:00";
	private static final String BILL_REPORT_ETL_TASK_NAME = "mohbilling.bill.report.etl.task";
	private static final long DEFAULT_BILL_REPORT_ETL_INTERVAL_SECONDS = 43200L;
	private static final String DEFAULT_BILL_REPORT_ETL_START_TIME = "05:00";
	/** One-shot rematerialize by IDs; never auto-started — IT starts it from the scheduler UI. */
	private static final String REMATERIALIZE_ETL_TASK_NAME = "mohbilling.etl.rematerialize.task";
	private static final String ETL_DIRTY_DRAIN_TASK_NAME = "mohbilling.etl.dirty.task";
	private static final long DEFAULT_ETL_DIRTY_DRAIN_INTERVAL_SECONDS = 10L;
	/** 0 = OpenMRS runs once and does not reschedule (true one-shot). */
	private static final long REMATERIALIZE_ETL_REPEAT_INTERVAL_SECONDS = 0L;

	protected Log log = LogFactory.getLog(this.getClass());

	/**
	 * @see BaseModuleActivator#started()
	 */
	public void started() {

		startIremboHttpLogWriter();
		scheduleIremboReconciliationTask();
		scheduleIremboCheckerForwardTask();
		scheduleAutoPayZeroBillTask();
		scheduleApprovalRequiredRefreshTask();
		scheduleInsuranceReportEtlTask();
		scheduleCashierReportEtlTask();
		scheduleBillReportEtlTask();
		registerRematerializeReportEtlTask();
		scheduleReportEtlDirtyDrainTask();
		log.info("MoH-Billing Module started");
	}

	/**
	 * @see BaseModuleActivator#stopped()
	 */
	public void stopped() {
		IremboHttpLogWriter.stop();
		shutdownIremboReconciliationTask();
		shutdownTask(IREMBO_CHECKER_TASK_NAME);
		shutdownAutoPayZeroBillTask();
		shutdownTask(APPROVAL_REQUIRED_TASK_NAME);
		shutdownInsuranceReportEtlTask();
		shutdownCashierReportEtlTask();
		shutdownBillReportEtlTask();
		shutdownRematerializeReportEtlTask();
		shutdownTask(ETL_DIRTY_DRAIN_TASK_NAME);
		log.info("MoH-Billing Module stopped");
	}

	private void startIremboHttpLogWriter() {
		try {
			List<SessionFactory> factories = Context.getRegisteredComponents(SessionFactory.class);
			if (factories == null || factories.isEmpty()) {
				log.warn("Irembo HTTP log writer was not started because no session factory is registered");
				return;
			}
			IremboHttpLogWriter.start(factories.get(0));
		}
		catch (Exception ex) {
			log.warn("Irembo HTTP log writer was not started", ex);
		}
	}

	private void scheduleIremboReconciliationTask() {
		try {
			boolean enabled = Boolean.parseBoolean(Context.getAdministrationService()
					.getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_SCHEDULER_ENABLED, "false"));

			String intervalGp = Context.getAdministrationService()
					.getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_SCHEDULER_INTERVAL_SECONDS, "120");
			long intervalSeconds = 120L;
			try {
				intervalSeconds = Long.parseLong(intervalGp);
			} catch (NumberFormatException nfe) {
				log.warn("Invalid interval value for " + BillingConstants.GLOBAL_PROPERTY_IREMBO_SCHEDULER_INTERVAL_SECONDS
						+ ": " + intervalGp + ". Using default 120 seconds.");
			}
			if (intervalSeconds <= 0) {
				intervalSeconds = 120L;
			}

			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(IREMBO_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(IREMBO_TASK_NAME);
			}
			task.setDescription("Periodic Irembo reconciliation task for mohbilling.");
			task.setTaskClass(IremboReconciliationTask.class.getName());
			task.setStartTime(new Date(System.currentTimeMillis() + 10_000L));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(enabled);
			task.setStarted(enabled);

			task = saveAndReloadTaskDefinition(schedulerService, task);
			if (enabled) {
				schedulerService.scheduleTask(task);
				log.info("Scheduled Irembo reconciliation task to run every " + intervalSeconds + " seconds.");
			} else {
				try {
					schedulerService.shutdownTask(task);
				} catch (SchedulerException ignored) {
					// no-op; task may not be running yet
				}
				log.info("Irembo reconciliation task is registered and visible in scheduler, but not auto-started.");
			}
		} catch (SchedulerException e) {
			IremboPayLogUtil.logFailure(log, "RECONCILIATION",
					"failed to schedule Irembo reconciliation task", e);
		}
	}

	/**
	 * Always scheduled; the task stays idle until the checker credentials and rwandaemr.hie.url are set.
	 */
	private void scheduleIremboCheckerForwardTask() {
		try {
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(IREMBO_CHECKER_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(IREMBO_CHECKER_TASK_NAME);
			}
			task.setDescription("Sends Irembo Pay HTTP logs to Irembo Checker through the HIE.");
			task.setTaskClass(IremboCheckerForwardTask.class.getName());
			task.setStartTime(new Date(System.currentTimeMillis() + 90_000L));
			task.setRepeatInterval(IREMBO_CHECKER_INTERVAL_SECONDS);
			task.setStartOnStartup(true);
			task.setStarted(true);
			task = saveAndReloadTaskDefinition(schedulerService, task);
			schedulerService.scheduleIfNotRunning(task);
			log.info("Scheduled Irembo Checker log forwarding every " + IREMBO_CHECKER_INTERVAL_SECONDS + " seconds.");
		}
		catch (Exception e) {
			log.error("Failed to schedule Irembo Checker log forwarding", e);
		}
	}

	private void shutdownIremboReconciliationTask() {
		try {
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(IREMBO_TASK_NAME);
			if (task != null) {
				schedulerService.shutdownTask(task);
				log.info("Stopped Irembo reconciliation task.");
			}
		} catch (SchedulerException e) {
			IremboPayLogUtil.logFailure(log, "RECONCILIATION",
					"failed to stop Irembo reconciliation task cleanly", e);
		}
	}

	private void scheduleAutoPayZeroBillTask() {
		try {
			boolean enabled = Boolean.parseBoolean(Context.getAdministrationService()
					.getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_AUTOPAY_ZERO_BILL, "false"));

			long intervalSeconds = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_AUTOPAY_TIME,
					String.valueOf(BillingConstants.DEFAULT_AUTOPAY_TIME_SECONDS)),
					BillingConstants.DEFAULT_AUTOPAY_TIME_SECONDS);

			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(AUTOPAY_ZERO_BILL_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(AUTOPAY_ZERO_BILL_TASK_NAME);
			}
			task.setDescription("Auto-pay and confirm patient bills with zero due amount after configured delay.");
			task.setTaskClass(AutoPayZeroBillTask.class.getName());
			task.setStartTime(new Date(System.currentTimeMillis() + 15_000L));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(enabled);
			task.setStarted(enabled);

			task = saveAndReloadTaskDefinition(schedulerService, task);
			if (enabled) {
				schedulerService.scheduleTask(task);
				log.info("Scheduled auto-pay zero bill task to run every " + intervalSeconds + " seconds.");
			} else {
				try {
					schedulerService.shutdownTask(task);
				} catch (SchedulerException ignored) {
					// no-op; task may not be running yet
				}
				log.info("Auto-pay zero bill task is registered and visible in scheduler, but not auto-started.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to schedule auto-pay zero bill task", e);
		}
	}

	/**
	 * Refreshes the procedures insurers must approve from RHIP, a minute after startup and then every
	 * {@link #APPROVAL_REQUIRED_INTERVAL_HOURS} hours (6 by default)
	 */
	private void scheduleApprovalRequiredRefreshTask() {
		try {
			long hours = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					APPROVAL_REQUIRED_INTERVAL_HOURS, "6"), 6L);
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(APPROVAL_REQUIRED_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(APPROVAL_REQUIRED_TASK_NAME);
			}
			task.setDescription("Refreshes from RHIP the procedures each insurer must approve before they are billed.");
			task.setTaskClass(RefreshApprovalRequiredProductsTask.class.getName());
			task.setStartTime(new Date(System.currentTimeMillis() + 60_000L));
			task.setRepeatInterval(hours * 60L * 60L);
			task.setStartOnStartup(true);
			task.setStarted(true);
			task = saveAndReloadTaskDefinition(schedulerService, task);
			schedulerService.scheduleTask(task);
			log.info("Scheduled the approval-required procedures refresh every " + hours + " hours.");
		}
		catch (SchedulerException e) {
			log.error("Failed to schedule the approval-required procedures refresh", e);
		}
	}

	private void shutdownTask(String name) {
		try {
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(name);
			if (task != null) {
				schedulerService.shutdownTask(task);
			}
		}
		catch (SchedulerException e) {
			log.warn("Failed to stop the task " + name, e);
		}
	}

	private void shutdownAutoPayZeroBillTask() {
		try {
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(AUTOPAY_ZERO_BILL_TASK_NAME);
			if (task != null) {
				schedulerService.shutdownTask(task);
				log.info("Stopped auto-pay zero bill task.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to stop auto-pay zero bill task cleanly", e);
		}
	}

	private void scheduleInsuranceReportEtlTask() {
		try {
			boolean enabled = Boolean.parseBoolean(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_SCHEDULER_ENABLED, "true"));
			long intervalSeconds = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_SCHEDULER_INTERVAL_SECONDS,
					String.valueOf(DEFAULT_INSURANCE_REPORT_ETL_INTERVAL_SECONDS)),
					DEFAULT_INSURANCE_REPORT_ETL_INTERVAL_SECONDS);
			String configuredStartTime = Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_SCHEDULER_START_TIME,
					DEFAULT_INSURANCE_REPORT_ETL_START_TIME);

			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(INSURANCE_REPORT_ETL_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(INSURANCE_REPORT_ETL_TASK_NAME);
			}
			task.setDescription("Materialize the MoH Billing insurance report from local billing tables.");
			task.setTaskClass(InsuranceReportEtlTask.class.getName());
			task.setStartTime(nextStartTime(configuredStartTime, new Date()));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(false);
			task.setStarted(enabled);
			task = saveAndReloadTaskDefinition(schedulerService, task);

			if (enabled) {
				schedulerService.scheduleIfNotRunning(task);
				log.info("Scheduled insurance report ETL task every " + intervalSeconds
						+ " seconds, starting at " + configuredStartTime + ".");
			} else {
				try {
					schedulerService.shutdownTask(task);
				} catch (SchedulerException ignored) {
					// Task may be registered without having been started.
				}
				log.info("Insurance report ETL task is registered but disabled.");
			}
		} catch (Exception e) {
			log.error("Failed to register insurance report ETL task", e);
		}
	}

	private void shutdownInsuranceReportEtlTask() {
		try {
			TaskDefinition task = Context.getSchedulerService().getTaskByName(INSURANCE_REPORT_ETL_TASK_NAME);
			if (task != null) {
				Context.getSchedulerService().shutdownTask(task);
				log.info("Stopped insurance report ETL task.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to stop insurance report ETL task cleanly", e);
		}
	}

	private void scheduleCashierReportEtlTask() {
		try {
			boolean enabled = Boolean.parseBoolean(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_CASHIER_REPORT_ETL_SCHEDULER_ENABLED, "true"));
			long intervalSeconds = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_CASHIER_REPORT_ETL_SCHEDULER_INTERVAL_SECONDS,
					String.valueOf(DEFAULT_CASHIER_REPORT_ETL_INTERVAL_SECONDS)),
					DEFAULT_CASHIER_REPORT_ETL_INTERVAL_SECONDS);
			String configuredStartTime = Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_CASHIER_REPORT_ETL_SCHEDULER_START_TIME,
					DEFAULT_CASHIER_REPORT_ETL_START_TIME);
			String startTime = validTimeOrDefault(configuredStartTime, DEFAULT_CASHIER_REPORT_ETL_START_TIME);

			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(CASHIER_REPORT_ETL_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(CASHIER_REPORT_ETL_TASK_NAME);
			}
			task.setDescription("Materialize the MoH Billing cashier report from local billing tables.");
			task.setTaskClass(CashierReportEtlTask.class.getName());
			task.setStartTime(nextStartTime(startTime, new Date()));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(false);
			task.setStarted(enabled);
			task = saveAndReloadTaskDefinition(schedulerService, task);

			if (enabled) {
				schedulerService.scheduleIfNotRunning(task);
				log.info("Scheduled cashier report ETL task every " + intervalSeconds
						+ " seconds, starting at " + startTime + ".");
			} else {
				try {
					schedulerService.shutdownTask(task);
				} catch (SchedulerException ignored) {
					// Task may be registered without having been started.
				}
				log.info("Cashier report ETL task is registered but disabled.");
			}
		} catch (Exception e) {
			log.error("Failed to register cashier report ETL task", e);
		}
	}

	private void shutdownCashierReportEtlTask() {
		try {
			TaskDefinition task = Context.getSchedulerService().getTaskByName(CASHIER_REPORT_ETL_TASK_NAME);
			if (task != null) {
				Context.getSchedulerService().shutdownTask(task);
				log.info("Stopped cashier report ETL task.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to stop cashier report ETL task cleanly", e);
		}
	}

	private void scheduleBillReportEtlTask() {
		try {
			boolean enabled = Boolean.parseBoolean(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_BILL_REPORT_ETL_SCHEDULER_ENABLED, "true"));
			long intervalSeconds = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_BILL_REPORT_ETL_SCHEDULER_INTERVAL_SECONDS,
					String.valueOf(DEFAULT_BILL_REPORT_ETL_INTERVAL_SECONDS)),
					DEFAULT_BILL_REPORT_ETL_INTERVAL_SECONDS);
			String configuredStartTime = Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_BILL_REPORT_ETL_SCHEDULER_START_TIME,
					DEFAULT_BILL_REPORT_ETL_START_TIME);
			String startTime = validTimeOrDefault(configuredStartTime, DEFAULT_BILL_REPORT_ETL_START_TIME);

			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(BILL_REPORT_ETL_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(BILL_REPORT_ETL_TASK_NAME);
			}
			task.setDescription("Materialize the MoH Billing CBHI Bill Report from local billing tables.");
			task.setTaskClass(BillReportEtlTask.class.getName());
			task.setStartTime(nextStartTime(startTime, new Date()));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(false);
			task.setStarted(enabled);
			task = saveAndReloadTaskDefinition(schedulerService, task);

			if (enabled) {
				schedulerService.scheduleIfNotRunning(task);
				log.info("Scheduled bill report ETL task every " + intervalSeconds
						+ " seconds, starting at " + startTime + ".");
			} else {
				try {
					schedulerService.shutdownTask(task);
				} catch (SchedulerException ignored) {
					// Task may be registered without having been started.
				}
				log.info("Bill report ETL task is registered but disabled.");
			}
		} catch (Exception e) {
			log.error("Failed to register bill report ETL task", e);
		}
	}

	private void shutdownBillReportEtlTask() {
		try {
			TaskDefinition task = Context.getSchedulerService().getTaskByName(BILL_REPORT_ETL_TASK_NAME);
			if (task != null) {
				Context.getSchedulerService().shutdownTask(task);
				log.info("Stopped bill report ETL task.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to stop bill report ETL task cleanly", e);
		}
	}

	/**
	 * Registers the one-shot rematerialize task so it appears under Administration → Scheduler.
	 * Does not start it; ITs set global-property ID lists then Start the task manually.
	 */
	private void registerRematerializeReportEtlTask() {
		try {
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(REMATERIALIZE_ETL_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(REMATERIALIZE_ETL_TASK_NAME);
			}
			task.setDescription(
					"One-shot rematerialize of selected Bill Report admissions and/or Insurance Report global bills "
							+ "(IDs from mohbilling.etl.rematerialize.* global properties). Start manually only.");
			task.setTaskClass(RematerializeReportEtlTask.class.getName());
			task.setStartTime(new Date());
			task.setRepeatInterval(REMATERIALIZE_ETL_REPEAT_INTERVAL_SECONDS);
			task.setStartOnStartup(false);
			task.setStarted(false);
			saveAndReloadTaskDefinition(schedulerService, task);
			try {
				schedulerService.shutdownTask(task);
			} catch (SchedulerException ignored) {
				// Not running is the expected state.
			}
			log.info("Registered rematerialize ETL task (manual Start, repeatInterval=0 one-shot).");
		} catch (Exception e) {
			log.error("Failed to register rematerialize ETL task", e);
		}
	}

	/**
	 * Background drain of {@code moh_bill_etl_dirty}. One admission per tick so a bill Save
	 * returns without rebuilding the report, and the server keeps a connection free for cashiers.
	 */
	private void scheduleReportEtlDirtyDrainTask() {
		try {
			long intervalSeconds = parsePositiveLong(Context.getAdministrationService().getGlobalProperty(
					BillingConstants.GLOBAL_PROPERTY_ETL_SYNC_INTERVAL_SECONDS,
					BillingConstants.DEFAULT_ETL_SYNC_INTERVAL_SECONDS),
					DEFAULT_ETL_DIRTY_DRAIN_INTERVAL_SECONDS);
			if (intervalSeconds < 5L) {
				intervalSeconds = 5L;
			}
			SchedulerService schedulerService = Context.getSchedulerService();
			TaskDefinition task = schedulerService.getTaskByName(ETL_DIRTY_DRAIN_TASK_NAME);
			if (task == null) {
				task = new TaskDefinition();
				task.setName(ETL_DIRTY_DRAIN_TASK_NAME);
			}
			task.setDescription(
					"Rebuilds one queued Bill/Insurance report admission at a time "
							+ "(moh_bill_etl_dirty). Started with the module.");
			task.setTaskClass(ReportEtlDirtyDrainTask.class.getName());
			task.setStartTime(new Date(System.currentTimeMillis() + 15_000L));
			task.setRepeatInterval(intervalSeconds);
			task.setStartOnStartup(true);
			task.setStarted(true);
			task = saveAndReloadTaskDefinition(schedulerService, task);
			try {
				schedulerService.shutdownTask(task);
			} catch (SchedulerException ignored) {
				// Not running yet, or already stopped so the new interval can be scheduled.
			}
			schedulerService.scheduleIfNotRunning(task);
			log.info("Scheduled report ETL dirty drain every " + intervalSeconds + " seconds.");
		} catch (Exception e) {
			log.error("Failed to register report ETL dirty drain task", e);
		}
	}

	private void shutdownRematerializeReportEtlTask() {
		try {
			TaskDefinition task = Context.getSchedulerService().getTaskByName(REMATERIALIZE_ETL_TASK_NAME);
			if (task != null) {
				Context.getSchedulerService().shutdownTask(task);
				log.info("Stopped rematerialize ETL task.");
			}
		} catch (SchedulerException e) {
			log.error("Failed to stop rematerialize ETL task cleanly", e);
		}
	}

	static Date nextStartTime(String configuredTime, Date now) {
		int hour = 1;
		int minute = 0;
		if (configuredTime != null && configuredTime.matches("(?:[01]\\d|2[0-3]):[0-5]\\d")) {
			String[] parts = configuredTime.split(":");
			hour = Integer.parseInt(parts[0]);
			minute = Integer.parseInt(parts[1]);
		}
		Calendar next = Calendar.getInstance();
		next.setTime(now);
		next.set(Calendar.HOUR_OF_DAY, hour);
		next.set(Calendar.MINUTE, minute);
		next.set(Calendar.SECOND, 0);
		next.set(Calendar.MILLISECOND, 0);
		if (!next.getTime().after(now)) {
			next.add(Calendar.DAY_OF_MONTH, 1);
		}
		return next.getTime();
	}

	static String validTimeOrDefault(String configuredTime, String defaultTime) {
		return configuredTime != null && configuredTime.matches("(?:[01]\\d|2[0-3]):[0-5]\\d")
				? configuredTime : defaultTime;
	}

	static TaskDefinition saveAndReloadTaskDefinition(SchedulerService schedulerService, TaskDefinition task)
			throws SchedulerException {
		String taskName = task.getName();
		schedulerService.saveTaskDefinition(task);
		TaskDefinition persistedTask = schedulerService.getTaskByName(taskName);
		if (persistedTask == null || persistedTask.getId() == null) {
			throw new SchedulerException("Scheduler task was not persisted with an id: " + taskName);
		}
		return persistedTask;
	}

	private long parsePositiveLong(String configured, long defaultValue) {
		try {
			long value = Long.parseLong(configured);
			return value > 0 ? value : defaultValue;
		} catch (NumberFormatException e) {
			log.warn("Invalid scheduler interval: " + configured + ". Using " + defaultValue + ".");
			return defaultValue;
		}
	}

}
