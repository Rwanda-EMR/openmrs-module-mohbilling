package org.openmrs.module.mohbilling.businesslogic;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

public class ReportEtlGateTest {

	@After
	public void release() {
		ReportEtlGate.resetForTests();
	}

	@Test
	public void tryAcquire_shouldAllowOnlyOneOwner() {
		Assert.assertTrue(ReportEtlGate.tryAcquire("drain", 0L));
		Assert.assertFalse(ReportEtlGate.tryAcquire("nightly", 0L));
		Assert.assertEquals("drain", ReportEtlGate.getOwner());
		ReportEtlGate.release();
		Assert.assertTrue(ReportEtlGate.tryAcquire("nightly", 0L));
		Assert.assertEquals("nightly", ReportEtlGate.getOwner());
	}
}
