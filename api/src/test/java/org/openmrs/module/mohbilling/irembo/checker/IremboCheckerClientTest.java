package org.openmrs.module.mohbilling.irembo.checker;

import java.util.Arrays;
import java.util.Date;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.IremboHttpLog;

public class IremboCheckerClientTest {

	@Test
	public void buildPayload_sendsPublicIpVersionAndEveryStoredField() {
		IremboHttpLog row = new IremboHttpLog();
		row.setId(1001L);
		row.setStartedAt(new Date(1797235200000L));
		row.setDurationMs(120);
		row.setHttpMethod("GET");
		row.setUrl("https://api.irembopay.com/payments/invoices/880");
		row.setHttpStatus(404);
		row.setRequestBody(null);
		row.setResponseBody("{}");
		row.setErrorMessage("not found");

		JSONObject payload = IremboCheckerClient.buildPayload(" 105.178.0.10 ", "2.5.5", Arrays.asList(row, null));

		Assert.assertEquals("105.178.0.10", payload.getString("reportedPublicIp"));
		Assert.assertEquals("2.5.5", payload.getString("openmrsVersion"));
		Assert.assertEquals(1, payload.getJSONArray("logs").length());
		JSONObject item = payload.getJSONArray("logs").getJSONObject(0);
		Assert.assertEquals(1001L, item.getLong("sourceLogId"));
		Assert.assertEquals("2026-12-14T08:00:00Z", item.getString("startedAt"));
		Assert.assertEquals(404, item.getInt("httpStatus"));
		Assert.assertEquals("not found", item.getString("errorMessage"));
		Assert.assertFalse(item.has("requestBody"));
	}

	@Test
	public void buildPayload_leavesOutAnUnknownPublicIp() {
		JSONObject payload = IremboCheckerClient.buildPayload(null, "2.5.5", null);
		Assert.assertFalse(payload.has("reportedPublicIp"));
		Assert.assertEquals(0, payload.getJSONArray("logs").length());
	}

	@Test
	public void batchIsSentOnlyWhenEveryRowIsInsertedOrAlreadyStored() {
		Assert.assertTrue(new IremboCheckerClient.BatchResult(3, 2, 1).acceptedAll(3));
		Assert.assertFalse(new IremboCheckerClient.BatchResult(3, 1, 1).acceptedAll(3));
		Assert.assertFalse(new IremboCheckerClient.BatchResult(-1, 0, 0).acceptedAll(3));
	}

	@Test
	public void baseUrlAddsTheIremboChannelOnce() {
		Assert.assertEquals("http://197.243.24.138:5001/irembo/api/v1",
				IremboCheckerClient.baseUrl("http://197.243.24.138:5001/"));
		Assert.assertNull(IremboCheckerClient.baseUrl("  "));
	}

	@Test
	public void publicIpMustLookLikeAnAddress() {
		Assert.assertTrue(IremboCheckerClient.looksLikeIp("41.74.10.20"));
		Assert.assertTrue(IremboCheckerClient.looksLikeIp("2001:db8::1"));
		Assert.assertFalse(IremboCheckerClient.looksLikeIp("<html>blocked</html>"));
	}

	@Test
	public void tokenExpiryFallsBackToOneHour() {
		Assert.assertEquals(1797235200000L, IremboCheckerClient.expiresAt("2026-12-14T08:00:00Z", 0L));
		Assert.assertEquals(3600000L, IremboCheckerClient.expiresAt("soon", 0L));
	}
}
