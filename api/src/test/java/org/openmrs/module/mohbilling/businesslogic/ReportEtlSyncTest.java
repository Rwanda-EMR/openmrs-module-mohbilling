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

	@Test
	public void normalizeSyncMode_shouldDefaultToQueue() {
		Assert.assertEquals("queue", ReportEtlSync.normalizeSyncMode(null));
		Assert.assertEquals("queue", ReportEtlSync.normalizeSyncMode("  "));
		Assert.assertEquals("queue", ReportEtlSync.normalizeSyncMode("QUEUE"));
		Assert.assertEquals("inline", ReportEtlSync.normalizeSyncMode("Inline"));
		Assert.assertEquals("off", ReportEtlSync.normalizeSyncMode("off"));
	}

	@Test
	public void clampDebounceSeconds_shouldStayBetween5And120() {
		Assert.assertEquals(15, ReportEtlSync.clampDebounceSeconds(null));
		Assert.assertEquals(15, ReportEtlSync.clampDebounceSeconds("nope"));
		Assert.assertEquals(5, ReportEtlSync.clampDebounceSeconds("0"));
		Assert.assertEquals(15, ReportEtlSync.clampDebounceSeconds("15"));
		Assert.assertEquals(120, ReportEtlSync.clampDebounceSeconds("999"));
	}

	@Test
	public void failureBackoffSeconds_shouldGrowAndCap() {
		Assert.assertEquals(15, ReportEtlSync.failureBackoffSeconds(1));
		Assert.assertEquals(30, ReportEtlSync.failureBackoffSeconds(2));
		Assert.assertEquals(600, ReportEtlSync.failureBackoffSeconds(80));
	}

	@Test
	public void resolveIds_shouldKeepKnownIdsWhenBillingIsMissing() {
		int[] ids = ReportEtlSync.resolveIds(null, 12, 0);
		Assert.assertEquals(12, ids[0]);
		Assert.assertEquals(0, ids[1]);
	}
}
