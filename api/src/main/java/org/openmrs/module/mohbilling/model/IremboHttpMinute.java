package org.openmrs.module.mohbilling.model;

import java.util.Date;

/**
 * Request count and average duration for one clock minute.
 */
public class IremboHttpMinute {

	private Date minute;
	private int requestCount;
	private Integer averageDurationMs;

	public IremboHttpMinute() {
	}

	public IremboHttpMinute(Date minute, int requestCount, Integer averageDurationMs) {
		this.minute = minute;
		this.requestCount = requestCount;
		this.averageDurationMs = averageDurationMs;
	}

	public Date getMinute() {
		return minute;
	}

	public void setMinute(Date minute) {
		this.minute = minute;
	}

	public int getRequestCount() {
		return requestCount;
	}

	public void setRequestCount(int requestCount) {
		this.requestCount = requestCount;
	}

	public Integer getAverageDurationMs() {
		return averageDurationMs;
	}

	public void setAverageDurationMs(Integer averageDurationMs) {
		this.averageDurationMs = averageDurationMs;
	}
}
