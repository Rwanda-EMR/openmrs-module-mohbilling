package org.openmrs.module.mohbilling.model;

/**
 * Number of Irembo HTTP calls that returned one status. A null status means no response was received.
 */
public class IremboHttpStatusCount {

	private Integer httpStatus;
	private int requestCount;

	public IremboHttpStatusCount() {
	}

	public IremboHttpStatusCount(Integer httpStatus, int requestCount) {
		this.httpStatus = httpStatus;
		this.requestCount = requestCount;
	}

	public Integer getHttpStatus() {
		return httpStatus;
	}

	public void setHttpStatus(Integer httpStatus) {
		this.httpStatus = httpStatus;
	}

	public int getRequestCount() {
		return requestCount;
	}

	public void setRequestCount(int requestCount) {
		this.requestCount = requestCount;
	}
}
