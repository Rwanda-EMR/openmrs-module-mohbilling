package org.openmrs.module.mohbilling.irembo.util;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class IremboHttpLogInterceptorTest {

	private HttpServer server;

	@After
	public void stopServer() {
		if (server != null) {
			server.stop(0);
		}
		IremboHttpLogWriter.clearRecorded();
	}

	@Test
	public void intercept_recordsMethodUrlStatusDurationAndBodiesWithoutConsumingTheResponse() throws Exception {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/payments/invoices", new com.sun.net.httpserver.HttpHandler() {
			@Override
			public void handle(HttpExchange exchange) throws IOException {
				byte[] response = "{\"success\":true,\"message\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(201, response.length);
				OutputStream out = exchange.getResponseBody();
				out.write(response);
				out.close();
			}
		});
		server.start();
		String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/payments/invoices";
		OkHttpClient client = new OkHttpClient.Builder()
				.addInterceptor(new IremboHttpLogInterceptor())
				.callTimeout(5, TimeUnit.SECONDS)
				.build();
		Request request = new Request.Builder()
				.url(url)
				.addHeader("irembopay-secretKey", "secret-must-not-be-stored")
				.post(RequestBody.create(MediaType.parse("application/json"), "{\"transactionId\":\"abc\"}"))
				.build();

		Response response = client.newCall(request).execute();
		String callerBody = response.body().string();
		response.close();

		Assert.assertEquals("{\"success\":true,\"message\":\"ok\"}", callerBody);
		IremboHttpCall recorded = IremboHttpLogWriter.pollRecorded(1000L);
		Assert.assertNotNull(recorded);
		Assert.assertEquals("POST", recorded.getHttpMethod());
		Assert.assertEquals(url, recorded.getUrl());
		Assert.assertEquals(Integer.valueOf(201), recorded.getHttpStatus());
		Assert.assertTrue(recorded.getDurationMs() >= 0);
		Assert.assertEquals("{\"transactionId\":\"abc\"}", recorded.getRequestBody());
		Assert.assertEquals("{\"success\":true,\"message\":\"ok\"}", recorded.getResponseBody());
		Assert.assertNull(recorded.getErrorMessage());
		Assert.assertFalse(String.valueOf(recorded.getRequestBody()).contains("secret-must-not-be-stored"));
		Assert.assertFalse(String.valueOf(recorded.getResponseBody()).contains("secret-must-not-be-stored"));
	}

	@Test
	public void offer_truncatesBodiesAndDropsWhenTheQueueIsFull() throws Exception {
		StringBuilder body = new StringBuilder();
		for (int i = 0; i < IremboHttpLogWriter.BODY_LIMIT + 50; i++) {
			body.append('a');
		}
		IremboHttpLogWriter.offer(new java.util.Date(), 12, "POST", "http://example.test/invoices", 200, body.toString(),
				body.toString(), null);
		IremboHttpCall recorded = IremboHttpLogWriter.pollRecorded(1000L);
		Assert.assertEquals(IremboHttpLogWriter.BODY_LIMIT, recorded.getRequestBody().length());
		Assert.assertEquals(IremboHttpLogWriter.BODY_LIMIT, recorded.getResponseBody().length());

		IremboHttpLogWriter.clearRecorded();
		for (int i = 0; i < IremboHttpLogWriter.QUEUE_CAPACITY; i++) {
			IremboHttpLogWriter.offer(new java.util.Date(), 1, "GET", "http://example.test/" + i, 200, null, null, null);
		}
		IremboHttpLogWriter.offer(new java.util.Date(), 1, "GET", "http://example.test/overflow", 200, null, null, null);
		int seen = 0;
		boolean sawOverflow = false;
		IremboHttpCall next = IremboHttpLogWriter.pollRecorded(50L);
		while (next != null) {
			seen++;
			if ("http://example.test/overflow".equals(next.getUrl())) {
				sawOverflow = true;
			}
			next = IremboHttpLogWriter.pollRecorded(10L);
		}
		Assert.assertEquals(IremboHttpLogWriter.QUEUE_CAPACITY, seen);
		Assert.assertFalse(sawOverflow);
	}
}
