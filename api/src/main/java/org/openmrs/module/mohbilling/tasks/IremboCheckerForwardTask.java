package org.openmrs.module.mohbilling.tasks;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.irembo.checker.IremboCheckerClient;
import org.openmrs.module.mohbilling.model.IremboHttpLog;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.scheduler.tasks.AbstractTask;
import org.openmrs.util.ConfigUtil;
import org.openmrs.util.OpenmrsConstants;

/**
 * Sends Irembo Pay HTTP log rows that Irembo Checker has not accepted yet. Does nothing until the checker
 * username, password, and {@code rwandaemr.hie.url} are configured.
 */
public class IremboCheckerForwardTask extends AbstractTask {

	static final int BATCH_SIZE = 500;
	static final int MAX_BATCHES_PER_RUN = 10;
	static final int MAX_ATTEMPTS = 5;

	private static final Log log = LogFactory.getLog(IremboCheckerForwardTask.class);

	@Override
	public void execute() {
		String hieUrl = StringUtils.trimToNull(ConfigUtil.getProperty(BillingConstants.GLOBAL_PROPERTY_HIE_URL));
		String username = StringUtils.trimToNull(
				ConfigUtil.getProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_CHECKER_USERNAME));
		String password = ConfigUtil.getProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_CHECKER_PASSWORD);
		if (hieUrl == null || username == null || StringUtils.isBlank(password)) {
			log.debug("Irembo Checker forwarding is off: HIE URL, checker username, or checker password is not set");
			return;
		}
		BillingService billingService = Context.getService(BillingService.class);
		String publicIp = IremboCheckerClient.publicIp(
				ConfigUtil.getProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_CHECKER_PUBLIC_IP));
		int forwarded = 0;
		for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
			List<IremboHttpLog> logs = billingService.getUnforwardedIremboHttpLogs(BATCH_SIZE, MAX_ATTEMPTS);
			if (logs == null || logs.isEmpty()) {
				break;
			}
			List<Long> ids = ids(logs);
			try {
				IremboCheckerClient.BatchResult result = IremboCheckerClient.sendBatch(hieUrl, username, password,
						publicIp, OpenmrsConstants.OPENMRS_VERSION_SHORT, logs);
				if (!result.acceptedAll(logs.size())) {
					recordFailure(billingService, ids, "Irembo Checker accepted "
							+ (result.getInserted() + result.getDuplicates()) + " of " + logs.size() + " log rows",
							null);
					break;
				}
				forwarded += billingService.markIremboHttpLogsForwarded(ids, new Date());
			}
			catch (IremboCheckerClient.LoginFailedException ex) {
				log.warn("Irembo Checker login failed; unsent rows wait for the next run without using a send attempt",
						ex);
				break;
			}
			catch (Exception ex) {
				recordFailure(billingService, ids, "Irembo Checker forwarding failed", ex);
				break;
			}
			if (logs.size() < BATCH_SIZE) {
				break;
			}
		}
		if (forwarded > 0) {
			log.info("Forwarded " + forwarded + " Irembo HTTP log rows to Irembo Checker");
		}
	}

	private static void recordFailure(BillingService billingService, List<Long> ids, String message, Exception cause) {
		try {
			billingService.recordIremboHttpLogForwardFailure(ids);
			int exhausted = billingService.countIremboHttpLogsOutOfAttempts(ids, MAX_ATTEMPTS);
			String outcome = exhausted > 0
					? "; " + exhausted + " rows reached " + MAX_ATTEMPTS + " failed sends and will not be sent again"
					: "; these rows will be sent again on the next run";
			if (cause == null) {
				log.warn(message + outcome);
			} else {
				log.warn(message + outcome, cause);
			}
		}
		catch (Exception ex) {
			log.warn("Could not record the failed Irembo Checker send", ex);
		}
	}

	private static List<Long> ids(List<IremboHttpLog> logs) {
		List<Long> ids = new ArrayList<Long>(logs.size());
		for (IremboHttpLog row : logs) {
			if (row != null && row.getId() != null) {
				ids.add(row.getId());
			}
		}
		return ids;
	}
}
