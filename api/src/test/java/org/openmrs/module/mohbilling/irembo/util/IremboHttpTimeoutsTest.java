package org.openmrs.module.mohbilling.irembo.util;

import org.junit.Assert;
import org.junit.Test;

public class IremboHttpTimeoutsTest {

	@Test
	public void defaultsMatchThePreviousHardcodedWaits() {
		IremboHttpTimeouts timeouts = IremboHttpTimeouts.defaults();
		Assert.assertEquals(120, timeouts.getConnectSeconds());
		Assert.assertEquals(180, timeouts.getReadSeconds());
		Assert.assertEquals(120, timeouts.getWriteSeconds());
		Assert.assertEquals(240, timeouts.getCallSeconds());
	}

	@Test
	public void blankOrInvalidValuesKeepTheDefaults() {
		IremboHttpTimeouts timeouts = IremboHttpTimeouts.of(" ", "abc", null, "");
		Assert.assertEquals(120, timeouts.getConnectSeconds());
		Assert.assertEquals(180, timeouts.getReadSeconds());
		Assert.assertEquals(120, timeouts.getWriteSeconds());
		Assert.assertEquals(240, timeouts.getCallSeconds());
	}

	@Test
	public void valuesOutsideTheAllowedRangeAreClamped() {
		IremboHttpTimeouts timeouts = IremboHttpTimeouts.of("1", "2000", "2", "10");
		Assert.assertEquals(IremboHttpTimeouts.MIN_CONNECT_SECONDS, timeouts.getConnectSeconds());
		Assert.assertEquals(IremboHttpTimeouts.MAX_READ_SECONDS, timeouts.getReadSeconds());
		Assert.assertEquals(IremboHttpTimeouts.MIN_WRITE_SECONDS, timeouts.getWriteSeconds());
		Assert.assertEquals(IremboHttpTimeouts.MAX_READ_SECONDS, timeouts.getCallSeconds());
	}

	@Test
	public void aLongerBatchReadWaitRaisesTheWholeCallTimeout() {
		IremboHttpTimeouts timeouts = IremboHttpTimeouts.of("120", "360", "120", "240");
		Assert.assertEquals(360, timeouts.getReadSeconds());
		Assert.assertEquals(360, timeouts.getCallSeconds());
	}

	@Test
	public void aLongerCallTimeoutIsKeptWhenItAlreadyCoversTheOtherWaits() {
		IremboHttpTimeouts timeouts = IremboHttpTimeouts.of("120", "300", "120", "480");
		Assert.assertEquals(300, timeouts.getReadSeconds());
		Assert.assertEquals(480, timeouts.getCallSeconds());
		Assert.assertEquals("120/300/120/480", timeouts.signature());
	}
}
