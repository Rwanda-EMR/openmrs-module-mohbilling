package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.Consommation;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.PatientServiceBill;

/**
 * Smoke tests for null-safe queue entry points (Context-backed refresh is integration-tested on EMR).
 */
public class ReportEtlSyncTest {

	@Test
	public void refreshHooks_shouldTolerateNullInputs() {
		ReportEtlSync.refreshAfterGlobalBillSave(null);
		ReportEtlSync.refreshAfterConsommationSave(null);
		ReportEtlSync.refreshAfterBilledItemSave(null);
		ReportEtlSync.refreshAfterBilledItemSave(new PatientServiceBill());
		ReportEtlSync.refreshAfterConsommationSave(new Consommation());
		ReportEtlSync.refreshAfterGlobalBillSave(new GlobalBill());
		Assert.assertTrue(true);
	}
}
