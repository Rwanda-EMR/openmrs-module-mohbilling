package org.openmrs.module.mohbilling.irembo.checker;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.openmrs.module.mohbilling.model.IremboHttpLog;

/**
 * Sends stored Irembo Pay HTTP logs to Irembo Checker through the HIE gateway. This client has no
 * logging interceptor, so its own calls never appear in the Irembo HTTP log.
 */
public final class IremboCheckerClient {

	static final String CHECKER_PATH = "/irembo/api/v1";
	static final long TOKEN_EARLY_REFRESH_MILLIS = 60_000L;
	static final long PUBLIC_IP_TTL_MILLIS = 6L * 60L * 60L * 1000L;
	static final long PUBLIC_IP_RETRY_MILLIS = 15L * 60L * 1000L;

	private static final Log log = LogFactory.getLog(IremboCheckerClient.class);
	private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
	private static final String[] PUBLIC_IP_URLS = { "https://api.ipify.org", "https://checkip.amazonaws.com" };
	private static final Pattern IPV4 = Pattern.compile("^(?:\\d{1,3}\\.){3}\\d{1,3}$");
	private static final Pattern IPV6 = Pattern.compile("^[0-9A-Fa-f:]{2,39}$");

	private static final OkHttpClient HTTP = new OkHttpClient.Builder()
			.connectTimeout(15, TimeUnit.SECONDS)
			.readTimeout(60, TimeUnit.SECONDS)
			.writeTimeout(60, TimeUnit.SECONDS)
			.callTimeout(120, TimeUnit.SECONDS)
			.build();

	private static final OkHttpClient IP_HTTP = new OkHttpClient.Builder()
			.connectTimeout(5, TimeUnit.SECONDS)
			.readTimeout(5, TimeUnit.SECONDS)
			.callTimeout(8, TimeUnit.SECONDS)
			.build();

	private static String cachedToken;
	private static long cachedTokenExpiresAt;
	private static String cachedTokenKey;

	private static String discoveredIp;
	private static long discoveredIpAt;
	private static long lastIpFailureAt;

	private IremboCheckerClient() {
	}

	/** Login to Irembo Checker failed, so no log row was sent. */
	public static final class LoginFailedException extends IOException {

		LoginFailedException(String message) {
			super(message);
		}

		LoginFailedException(String message, Throwable cause) {
			super(message, cause);
		}
	}

	/** Result of one batch post. */
	public static final class BatchResult {
		private final int received;
		private final int inserted;
		private final int duplicates;

		BatchResult(int received, int inserted, int duplicates) {
			this.received = received;
			this.inserted = inserted;
			this.duplicates = duplicates;
		}

		public int getReceived() {
			return received;
		}

		public int getInserted() {
			return inserted;
		}

		public int getDuplicates() {
			return duplicates;
		}

		public boolean acceptedAll(int sent) {
			return received == sent && inserted + duplicates == sent;
		}
	}

	public static String baseUrl(String hieUrl) {
		String trimmed = StringUtils.trimToNull(hieUrl);
		if (trimmed == null) {
			return null;
		}
		while (trimmed.endsWith("/")) {
			trimmed = trimmed.substring(0, trimmed.length() - 1);
		}
		return trimmed + CHECKER_PATH;
	}

	public static BatchResult sendBatch(String hieUrl, String username, String password, String publicIp,
			String openmrsVersion, List<IremboHttpLog> logs) throws IOException {
		String base = baseUrl(hieUrl);
		String body = buildPayload(publicIp, openmrsVersion, logs).toString();
		String token = token(base, username, password, false);
		try (Response response = post(base + "/irembo/logs", body, token)) {
			if (response.code() == 401) {
				response.close();
				token = token(base, username, password, true);
				try (Response retried = post(base + "/irembo/logs", body, token)) {
					return readBatchResult(retried);
				}
			}
			return readBatchResult(response);
		}
	}

	static JSONObject buildPayload(String publicIp, String openmrsVersion, List<IremboHttpLog> logs) {
		JSONObject payload = new JSONObject();
		if (StringUtils.isNotBlank(publicIp)) {
			payload.put("reportedPublicIp", publicIp.trim());
		}
		if (StringUtils.isNotBlank(openmrsVersion)) {
			payload.put("openmrsVersion", StringUtils.left(openmrsVersion.trim(), 64));
		}
		JSONArray items = new JSONArray();
		if (logs != null) {
			for (IremboHttpLog row : logs) {
				if (row == null || row.getId() == null || row.getStartedAt() == null) {
					continue;
				}
				JSONObject item = new JSONObject();
				item.put("sourceLogId", row.getId());
				item.put("startedAt", row.getStartedAt().toInstant().toString());
				item.put("durationMs", row.getDurationMs());
				item.put("httpMethod", row.getHttpMethod());
				item.put("url", row.getUrl());
				item.put("httpStatus", row.getHttpStatus());
				item.put("requestBody", row.getRequestBody());
				item.put("responseBody", row.getResponseBody());
				item.put("errorMessage", row.getErrorMessage());
				items.put(item);
			}
		}
		payload.put("logs", items);
		return payload;
	}

	/**
	 * Public IP this server uses on the internet, cached for six hours. Returns {@code fallback} when
	 * discovery fails, and waits fifteen minutes before trying discovery again.
	 */
	public static synchronized String publicIp(String fallback) {
		long now = System.currentTimeMillis();
		if (discoveredIp != null && now - discoveredIpAt < PUBLIC_IP_TTL_MILLIS) {
			return discoveredIp;
		}
		if (now - lastIpFailureAt >= PUBLIC_IP_RETRY_MILLIS) {
			for (String url : PUBLIC_IP_URLS) {
				String ip = fetchIp(url);
				if (ip != null) {
					discoveredIp = ip;
					discoveredIpAt = now;
					return ip;
				}
			}
			lastIpFailureAt = now;
		}
		if (discoveredIp != null) {
			return discoveredIp;
		}
		return StringUtils.trimToNull(fallback);
	}

	static boolean looksLikeIp(String value) {
		return value != null && value.length() <= 64 && (IPV4.matcher(value).matches()
				|| (value.contains(":") && IPV6.matcher(value).matches()));
	}

	private static String fetchIp(String url) {
		Request request = new Request.Builder().url(url).get().build();
		try (Response response = IP_HTTP.newCall(request).execute()) {
			ResponseBody body = response.body();
			if (!response.isSuccessful() || body == null) {
				return null;
			}
			String ip = StringUtils.trimToNull(body.string());
			return looksLikeIp(ip) ? ip : null;
		}
		catch (IOException | RuntimeException ex) {
			log.debug("Public IP lookup failed at " + url, ex);
			return null;
		}
	}

	private static synchronized String token(String base, String username, String password, boolean forceLogin)
			throws IOException {
		String key = base + "\n" + username + "\n" + password;
		long now = System.currentTimeMillis();
		if (!forceLogin && cachedToken != null && key.equals(cachedTokenKey)
				&& now < cachedTokenExpiresAt - TOKEN_EARLY_REFRESH_MILLIS) {
			return cachedToken;
		}
		cachedToken = null;
		JSONObject credentials = new JSONObject();
		credentials.put("username", username);
		credentials.put("password", password);
		Request request = new Request.Builder()
				.url(base + "/auth/login")
				.addHeader("Accept", "application/json")
				.post(RequestBody.create(credentials.toString(), JSON))
				.build();
		try (Response response = HTTP.newCall(request).execute()) {
			String text = bodyText(response);
			if (!response.isSuccessful()) {
				throw new LoginFailedException("Irembo Checker login failed with HTTP " + response.code());
			}
			JSONObject json = new JSONObject(text);
			String token = StringUtils.trimToNull(json.optString("token", null));
			if (token == null) {
				throw new LoginFailedException("Irembo Checker login returned no token");
			}
			cachedToken = token;
			cachedTokenKey = key;
			cachedTokenExpiresAt = expiresAt(json.optString("expiresAt", null), now);
			return token;
		}
		catch (LoginFailedException ex) {
			throw ex;
		}
		catch (JSONException ex) {
			throw new LoginFailedException("Irembo Checker login returned invalid JSON", ex);
		}
		catch (IOException ex) {
			throw new LoginFailedException("Irembo Checker login could not be reached", ex);
		}
	}

	static long expiresAt(String value, long now) {
		if (StringUtils.isNotBlank(value)) {
			try {
				return Instant.parse(value.trim()).toEpochMilli();
			}
			catch (DateTimeParseException ignored) {
				// fall through to a short default
			}
		}
		return now + 60L * 60L * 1000L;
	}

	private static Response post(String url, String body, String token) throws IOException {
		Request request = new Request.Builder()
				.url(url)
				.addHeader("Accept", "application/json")
				.addHeader("Authorization", "Bearer " + token)
				.post(RequestBody.create(body, JSON))
				.build();
		return HTTP.newCall(request).execute();
	}

	private static BatchResult readBatchResult(Response response) throws IOException {
		String text = bodyText(response);
		if (!response.isSuccessful()) {
			throw new IOException("Irembo Checker rejected the log batch with HTTP " + response.code() + ": "
					+ StringUtils.left(text, 300));
		}
		try {
			JSONObject json = new JSONObject(text);
			return new BatchResult(json.optInt("received", -1), json.optInt("inserted", 0),
					json.optInt("duplicates", 0));
		}
		catch (JSONException ex) {
			throw new IOException("Irembo Checker returned invalid JSON for the log batch", ex);
		}
	}

	private static String bodyText(Response response) throws IOException {
		ResponseBody body = response.body();
		return body == null ? "" : body.string();
	}
}
