package org.openmrs.module.mohbilling.irembo.util;

import java.util.Date;

/**
 * One Irembo Pay HTTP call, already truncated for storage.
 */
public class IremboHttpCall {

	private final Date startedAt;
	private final int durationMs;
	private final String httpMethod;
	private final String url;
	private final Integer httpStatus;
	private final String requestBody;
	private final String responseBody;
	private final String errorMessage;

	public IremboHttpCall(Date startedAt, int durationMs, String httpMethod, String url, Integer httpStatus,
			String requestBody, String responseBody, String errorMessage) {
		this.startedAt = startedAt;
		this.durationMs = durationMs;
		this.httpMethod = httpMethod;
		this.url = url;
		this.httpStatus = httpStatus;
		this.requestBody = requestBody;
		this.responseBody = responseBody;
		this.errorMessage = errorMessage;
	}

	public Date getStartedAt() {
		return startedAt;
	}

	public int getDurationMs() {
		return durationMs;
	}

	public String getHttpMethod() {
		return httpMethod;
	}

	public String getUrl() {
		return url;
	}

	public Integer getHttpStatus() {
		return httpStatus;
	}

	public String getRequestBody() {
		return requestBody;
	}

	public String getResponseBody() {
		return responseBody;
	}

	public String getErrorMessage() {
		return errorMessage;
	}
}
