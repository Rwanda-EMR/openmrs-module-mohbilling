package org.openmrs.module.mohbilling.irembo.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import okio.BufferedSource;

/**
 * Records method, URL, timing, and bodies for every Irembo Pay call. The response body stays
 * readable by the caller. The secret key header is never copied.
 */
public class IremboHttpLogInterceptor implements Interceptor {

	@Override
	public Response intercept(Chain chain) throws IOException {
		Request request = chain.request();
		String requestBody = requestText(request);
		Date startedAt = new Date();
		long startedNanos = System.nanoTime();
		try {
			Response response = chain.proceed(request);
			String responseBody = responseText(response);
			IremboHttpLogWriter.offer(startedAt, elapsedMs(startedNanos), request.method(), request.url().toString(),
					response.code(), requestBody, responseBody, null);
			return response;
		}
		catch (IOException ex) {
			IremboHttpLogWriter.offer(startedAt, elapsedMs(startedNanos), request.method(), request.url().toString(),
					null, requestBody, null, ex.getMessage());
			throw ex;
		}
	}

	private static String requestText(Request request) {
		RequestBody body = request.body();
		if (body == null) {
			return null;
		}
		try {
			Buffer buffer = new Buffer();
			body.writeTo(buffer);
			return buffer.readString(StandardCharsets.UTF_8);
		}
		catch (Exception ex) {
			return null;
		}
	}

	private static String responseText(Response response) throws IOException {
		ResponseBody body = response.body();
		if (body == null) {
			return null;
		}
		BufferedSource source = body.source();
		source.request(Long.MAX_VALUE);
		return source.getBuffer().clone().readString(StandardCharsets.UTF_8);
	}

	private static int elapsedMs(long startedNanos) {
		long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos);
		if (elapsed < 0) {
			return 0;
		}
		if (elapsed > Integer.MAX_VALUE) {
			return Integer.MAX_VALUE;
		}
		return (int) elapsed;
	}
}
