package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.BillReportItem;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceRate;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class BillReportShareAlignTest {

	@Test
	public void rateOnOrBefore_usesTheLatestRateThatStartedOnOrBeforeTheClosingDay() {
		Insurance insurance = new Insurance();
		insurance.addInsuranceRate(rate(1, 90f, date(2026, Calendar.JANUARY, 1, 0), null));
		insurance.addInsuranceRate(rate(2, 80f, date(2026, Calendar.JUNE, 1, 0), null));
		insurance.addInsuranceRate(rate(3, 75f, date(2026, Calendar.JUNE, 1, 10), null));
		insurance.addInsuranceRate(rate(4, 70f, date(2026, Calendar.DECEMBER, 1, 0), null));

		InsuranceRate july = BillReportUtil.rateOnOrBefore(insurance, date(2026, Calendar.JULY, 15, 16));
		Assert.assertEquals(Integer.valueOf(3), july.getInsuranceRateId());

		InsuranceRate sameMorning = BillReportUtil.rateOnOrBefore(insurance, date(2026, Calendar.JUNE, 1, 8));
		Assert.assertEquals(Integer.valueOf(2), sameMorning.getInsuranceRateId());
	}

	@Test
	public void applyFlatFeeShares_chargesTheFlatFeeOncePerMonthAndLeavesPercentageLinesAlone() {
		BillReportItem augustFirst = line(date(2026, Calendar.AUGUST, 2, 9), "600", "120", "480");
		BillReportItem augustSecond = line(date(2026, Calendar.AUGUST, 3, 9), "400", "80", "320");
		BillReportItem september = line(date(2026, Calendar.SEPTEMBER, 4, 9), "500", "100", "400");
		BillReportItem percentage = line(date(2026, Calendar.OCTOBER, 1, 9), "300", "60", "240");
		List<BillReportItem> lines = Arrays.asList(augustFirst, augustSecond, september, percentage);

		BillReportUtil.applyFlatFeeShares(lines, Arrays.asList(new BigDecimal("200"), new BigDecimal("200"),
				new BigDecimal("200"), BigDecimal.ZERO));

		Assert.assertEquals(new BigDecimal("200"), augustFirst.getCoPayment());
		Assert.assertEquals(new BigDecimal("400"), augustFirst.getRssbPayment());
		Assert.assertEquals(new BigDecimal("0"), augustSecond.getCoPayment());
		Assert.assertEquals(new BigDecimal("400"), augustSecond.getRssbPayment());
		Assert.assertEquals(new BigDecimal("200"), september.getCoPayment());
		Assert.assertEquals(new BigDecimal("300"), september.getRssbPayment());
		Assert.assertEquals(new BigDecimal("60"), percentage.getCoPayment());
		Assert.assertEquals(new BigDecimal("240"), percentage.getRssbPayment());
	}

	private static BillReportItem line(Date admissionDate, String total, String patient, String insurer) {
		BillReportItem item = new BillReportItem();
		item.setAdmissionDate(admissionDate);
		item.setTotalInvoice(new BigDecimal(total));
		item.setCoPayment(new BigDecimal(patient));
		item.setRssbPayment(new BigDecimal(insurer));
		return item;
	}

	private static InsuranceRate rate(int id, float percent, Date start, BigDecimal flatFee) {
		InsuranceRate rate = new InsuranceRate();
		rate.setInsuranceRateId(Integer.valueOf(id));
		rate.setRate(Float.valueOf(percent));
		rate.setStartDate(start);
		rate.setFlatFee(flatFee);
		rate.setRetired(Boolean.FALSE);
		return rate;
	}

	private static Date date(int year, int month, int day, int hour) {
		Calendar calendar = Calendar.getInstance();
		calendar.set(year, month, day, hour, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}
}
