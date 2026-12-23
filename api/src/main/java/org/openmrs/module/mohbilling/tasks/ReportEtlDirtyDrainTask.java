package org.openmrs.module.mohbilling.tasks;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.InsuranceReportEtlSettings;
import org.openmrs.module.mohbilling.businesslogic.ReportEtlGate;
import org.openmrs.module.mohbilling.businesslogic.ReportEtlSync;
import org.openmrs.module.mohbilling.model.ReportEtlDirtyMark;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.scheduler.tasks.AbstractTask;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Rebuilds one queued admission (Bill report) and its global bill (Insurance report), then returns
 * so the next scheduler tick can do the next one. Uses the same builders as a manual rematerialize.
 */
public class ReportEtlDirtyDrainTask extends AbstractTask {

	private static final Log log = LogFactory.getLog(ReportEtlDirtyDrainTask.class);
	/** If the JVM dies mid-rebuild, the row becomes eligible again after this lease. */
	private static final int LEASE_SECONDS = 600;
	private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

	@Override
	public void execute() {
		if (!RUNNING.compareAndSet(false, true)) {
			return;
		}
		boolean gateHeld = false;
		try {
			if (!ReportEtlGate.tryAcquire("etl-dirty", 0L)) {
				log.debug("ReportEtlDirtyDrainTask: skipped, another report rebuild holds the gate");
				return;
			}
			gateHeld = true;
			drainOne();
		} catch (Exception e) {
			log.warn("ReportEtlDirtyDrainTask: tick failed: " + e.getMessage(), e);
		} finally {
			if (gateHeld) {
				ReportEtlGate.release();
			}
			RUNNING.set(false);
		}
	}

	private void drainOne() {
		BillingService billing = Context.getService(BillingService.class);
		ReportEtlDirtyMark mark = billing.claimNextReportEtlDirty(LEASE_SECONDS);
		if (mark == null) {
			return;
		}
		long startedMs = System.currentTimeMillis();
		try {
			int[] ids = ReportEtlSync.resolveIds(billing, mark.getAdmissionId(), mark.getGlobalBillId());
			if (ids[0] == 0 && ids[1] == 0) {
				billing.completeReportEtlDirty(mark);
				log.warn("ReportEtlDirtyDrainTask: dropped mark with no admission or global bill "
						+ mark.getAdmissionId() + "/" + mark.getGlobalBillId());
				return;
			}
			InsuranceReportEtlSettings settings = InsuranceReportEtlSettings.load(Context.getAdministrationService());
			int billRows = 0;
			int insuranceRows = 0;
			if (ids[0] > 0) {
				billRows = billing.refreshBillReportEtlForAdmission(ids[0]);
			}
			if (ids[1] > 0) {
				insuranceRows = billing.refreshInsuranceReportEtlForGlobalBill(ids[1],
						settings.getImagingServiceIds(), settings.getProcedureServiceIds(),
						settings.getEtlStartDate());
			}
			boolean cleared = billing.completeReportEtlDirty(mark);
			log.info("ReportEtlDirtyDrainTask: admissionId=" + ids[0] + " globalBillId=" + ids[1]
					+ " billRows=" + billRows + " insuranceRows=" + insuranceRows
					+ " cleared=" + cleared + " elapsedMs=" + (System.currentTimeMillis() - startedMs));
		} catch (Exception e) {
			int backoff = ReportEtlSync.failureBackoffSeconds(mark.getAttempts() + 1);
			billing.postponeReportEtlDirty(mark, backoff, e.getMessage());
			log.warn("ReportEtlDirtyDrainTask: rebuild failed admissionId=" + mark.getAdmissionId()
					+ " globalBillId=" + mark.getGlobalBillId() + " retryInSeconds=" + backoff
					+ ": " + e.getMessage(), e);
		}
	}
}
