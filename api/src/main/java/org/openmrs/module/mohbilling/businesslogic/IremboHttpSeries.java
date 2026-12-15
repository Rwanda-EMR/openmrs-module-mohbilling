package org.openmrs.module.mohbilling.businesslogic;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openmrs.module.mohbilling.model.IremboHttpMinute;

/**
 * Fills empty minutes so the chart has one point per clock minute.
 */
public final class IremboHttpSeries {

	private IremboHttpSeries() {
	}

	public static List<IremboHttpMinute> fill(Date from, Date to, List<IremboHttpMinute> actual) {
		List<IremboHttpMinute> series = new ArrayList<IremboHttpMinute>();
		if (from == null || to == null || to.before(from)) {
			return series;
		}
		Map<Long, IremboHttpMinute> byMinute = new LinkedHashMap<Long, IremboHttpMinute>();
		if (actual != null) {
			for (IremboHttpMinute minute : actual) {
				if (minute != null && minute.getMinute() != null) {
					byMinute.put(floorMinute(minute.getMinute()).getTime(), minute);
				}
			}
		}
		Calendar cursor = Calendar.getInstance();
		cursor.setTime(floorMinute(from));
		Calendar end = Calendar.getInstance();
		end.setTime(floorMinute(to));
		while (!cursor.after(end)) {
			Date minute = cursor.getTime();
			IremboHttpMinute found = byMinute.get(minute.getTime());
			if (found == null || found.getRequestCount() <= 0) {
				series.add(new IremboHttpMinute(minute, 0, null));
			}
			else {
				series.add(new IremboHttpMinute(minute, found.getRequestCount(), found.getAverageDurationMs()));
			}
			cursor.add(Calendar.MINUTE, 1);
		}
		return series;
	}

	/**
	 * {@code count} clock minutes ending at the minute of {@code now}, inclusive.
	 * Index 0 is the first minute, index 1 is that same end minute.
	 */
	public static Date[] lastMinutes(Date now, int count) {
		Calendar end = Calendar.getInstance();
		end.setTime(now == null ? new Date() : now);
		end.set(Calendar.SECOND, 0);
		end.set(Calendar.MILLISECOND, 0);
		Calendar start = (Calendar) end.clone();
		int minutes = count < 1 ? 1 : count;
		start.add(Calendar.MINUTE, 1 - minutes);
		return new Date[] { start.getTime(), end.getTime() };
	}

	public static Date floorMinute(Date value) {
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(value);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}
}
