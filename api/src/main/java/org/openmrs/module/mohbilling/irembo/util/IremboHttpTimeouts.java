package org.openmrs.module.mohbilling.irembo.util;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.util.ConfigUtil;

/**
 * Irembo Pay HTTP wait times, read from global properties so a facility can give
 * slow batch requests more time without a code change.
 */
public final class IremboHttpTimeouts {

	public static final int DEFAULT_CONNECT_SECONDS = 120;
	public static final int DEFAULT_READ_SECONDS = 180;
	public static final int DEFAULT_WRITE_SECONDS = 120;
	public static final int DEFAULT_CALL_SECONDS = 240;

	public static final int MIN_CONNECT_SECONDS = 5;
	public static final int MAX_CONNECT_SECONDS = 300;
	public static final int MIN_READ_SECONDS = 10;
	public static final int MAX_READ_SECONDS = 900;
	public static final int MIN_WRITE_SECONDS = 10;
	public static final int MAX_WRITE_SECONDS = 300;
	public static final int MIN_CALL_SECONDS = 30;
	public static final int MAX_CALL_SECONDS = 900;

	private static final Log log = LogFactory.getLog(IremboHttpTimeouts.class);

	private final int connectSeconds;
	private final int readSeconds;
	private final int writeSeconds;
	private final int callSeconds;

	IremboHttpTimeouts(int connectSeconds, int readSeconds, int writeSeconds, int callSeconds) {
		this.connectSeconds = connectSeconds;
		this.readSeconds = readSeconds;
		this.writeSeconds = writeSeconds;
		this.callSeconds = callSeconds;
	}

	public static IremboHttpTimeouts defaults() {
		return of(Integer.toString(DEFAULT_CONNECT_SECONDS), Integer.toString(DEFAULT_READ_SECONDS),
				Integer.toString(DEFAULT_WRITE_SECONDS), Integer.toString(DEFAULT_CALL_SECONDS));
	}

	/**
	 * Current wait times. Missing, blank, or invalid properties keep the defaults.
	 * The call timeout is raised when it is shorter than the connect, read, or write timeout,
	 * so a longer read wait is not cut off by the whole-call ceiling.
	 */
	public static IremboHttpTimeouts current() {
		return of(
				readProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_CONNECT_TIMEOUT_SECONDS,
						BillingConstants.DEFAULT_IREMBO_CONNECT_TIMEOUT_SECONDS),
				readProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_READ_TIMEOUT_SECONDS,
						BillingConstants.DEFAULT_IREMBO_READ_TIMEOUT_SECONDS),
				readProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_WRITE_TIMEOUT_SECONDS,
						BillingConstants.DEFAULT_IREMBO_WRITE_TIMEOUT_SECONDS),
				readProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_CALL_TIMEOUT_SECONDS,
						BillingConstants.DEFAULT_IREMBO_CALL_TIMEOUT_SECONDS));
	}

	static IremboHttpTimeouts of(String connect, String read, String write, String call) {
		int connectSeconds = clamp(connect, DEFAULT_CONNECT_SECONDS, MIN_CONNECT_SECONDS, MAX_CONNECT_SECONDS);
		int readSeconds = clamp(read, DEFAULT_READ_SECONDS, MIN_READ_SECONDS, MAX_READ_SECONDS);
		int writeSeconds = clamp(write, DEFAULT_WRITE_SECONDS, MIN_WRITE_SECONDS, MAX_WRITE_SECONDS);
		int callSeconds = clamp(call, DEFAULT_CALL_SECONDS, MIN_CALL_SECONDS, MAX_CALL_SECONDS);
		int longestPart = Math.max(connectSeconds, Math.max(readSeconds, writeSeconds));
		if (callSeconds < longestPart) {
			callSeconds = Math.min(longestPart, MAX_CALL_SECONDS);
		}
		return new IremboHttpTimeouts(connectSeconds, readSeconds, writeSeconds, callSeconds);
	}

	static int clamp(String raw, int defaultValue, int min, int max) {
		int value = defaultValue;
		if (raw != null && raw.trim().length() > 0) {
			try {
				value = Integer.parseInt(raw.trim());
			}
			catch (NumberFormatException ignored) {
				value = defaultValue;
			}
		}
		if (value < min) {
			return min;
		}
		if (value > max) {
			return max;
		}
		return value;
	}

	private static String readProperty(String name, String defaultValue) {
		try {
			if (!Context.isSessionOpen()) {
				return defaultValue;
			}
			String value = ConfigUtil.getGlobalProperty(name);
			if (value == null || value.trim().isEmpty()) {
				return defaultValue;
			}
			return value;
		}
		catch (Exception ex) {
			log.warn("Could not read " + name + "; using " + defaultValue + " seconds", ex);
			return defaultValue;
		}
	}

	public int getConnectSeconds() {
		return connectSeconds;
	}

	public int getReadSeconds() {
		return readSeconds;
	}

	public int getWriteSeconds() {
		return writeSeconds;
	}

	public int getCallSeconds() {
		return callSeconds;
	}

	public String signature() {
		return connectSeconds + "/" + readSeconds + "/" + writeSeconds + "/" + callSeconds;
	}
}
