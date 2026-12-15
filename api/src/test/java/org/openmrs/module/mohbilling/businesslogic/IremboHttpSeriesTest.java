package org.openmrs.module.mohbilling.businesslogic;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.IremboHttpMinute;

public class IremboHttpSeriesTest {

	@Test
	public void fill_includesEmptyMinutesAndKeepsAveragesOnlyWhereCallsExist() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.DECEMBER, 8, 13, 20, 15);
		calendar.set(Calendar.MILLISECOND, 0);
		Date from = calendar.getTime();
		calendar.set(2026, Calendar.DECEMBER, 8, 13, 22, 40);
		Date to = calendar.getTime();
		calendar.set(2026, Calendar.DECEMBER, 8, 13, 21, 0);
		calendar.set(Calendar.SECOND, 0);
		IremboHttpMinute middle = new IremboHttpMinute(calendar.getTime(), 3, 450);

		List<IremboHttpMinute> series = IremboHttpSeries.fill(from, to, Arrays.asList(middle));

		Assert.assertEquals(3, series.size());
		Assert.assertEquals(0, series.get(0).getRequestCount());
		Assert.assertNull(series.get(0).getAverageDurationMs());
		Assert.assertEquals(3, series.get(1).getRequestCount());
		Assert.assertEquals(Integer.valueOf(450), series.get(1).getAverageDurationMs());
		Assert.assertEquals(0, series.get(2).getRequestCount());
		Assert.assertNull(series.get(2).getAverageDurationMs());
	}

	@Test
	public void lastMinutes_isThirtyClockMinutesEndingNow() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.DECEMBER, 8, 14, 15, 40);
		calendar.set(Calendar.MILLISECOND, 0);
		Date[] window = IremboHttpSeries.lastMinutes(calendar.getTime(), 30);
		List<IremboHttpMinute> series = IremboHttpSeries.fill(window[0], window[1], null);

		Assert.assertEquals(30, series.size());
		calendar.set(2026, Calendar.DECEMBER, 8, 13, 46, 0);
		Assert.assertEquals(calendar.getTime(), series.get(0).getMinute());
		calendar.set(2026, Calendar.DECEMBER, 8, 14, 15, 0);
		Assert.assertEquals(calendar.getTime(), series.get(29).getMinute());
	}
}
