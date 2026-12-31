package org.openmrs.module.mohbilling.model;

import java.util.Date;

/**
 * Number of Irembo HTTP calls on one day that returned one status. A null status means no response was received.
 */
public class IremboHttpStatusDay {

	private Date day;
	private Integer httpStatus;
	private int requestCount;

	public IremboHttpStatusDay() {
	}

	public IremboHttpStatusDay(Date day, Integer httpStatus, int requestCount) {
		this.day = day;
		this.httpStatus = httpStatus;
		this.requestCount = requestCount;
	}

	public Date getDay() {
		return day;
	}

	public void setDay(Date day) {
		this.day = day;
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
