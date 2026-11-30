package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.model.GlobalBill;

import java.util.Calendar;
import java.util.Date;

/**
 * Guards for {@link AdmissionUtil#alignTargetAdmissionDateToSource} that do not hit the DB.
 */
public class AdmissionUtilAlignTest {

	@Test
	public void alignTargetAdmissionDateToSource_shouldNoOpWhenSameGlobalBill() {
		Date sourceDate = day(2026, Calendar.AUGUST, 10);
		Date targetDate = day(2026, Calendar.NOVEMBER, 5);
		GlobalBill source = globalBill(1, sourceDate);
		GlobalBill target = globalBill(1, targetDate);

		Assert.assertFalse(AdmissionUtil.alignTargetAdmissionDateToSource(source, target));
		Assert.assertEquals(targetDate, target.getAdmission().getAdmissionDate());
	}

	@Test
	public void alignTargetAdmissionDateToSource_shouldNoOpWhenSourceDateMissing() {
		Date targetDate = day(2026, Calendar.NOVEMBER, 5);
		GlobalBill target = globalBill(20, targetDate);
		Assert.assertFalse(AdmissionUtil.alignTargetAdmissionDateToSource(globalBill(10, null), target));
		Assert.assertEquals(targetDate, target.getAdmission().getAdmissionDate());
	}

	@Test
	public void alignTargetAdmissionDateToSource_shouldNoOpWhenNullBills() {
		Assert.assertFalse(AdmissionUtil.alignTargetAdmissionDateToSource(null, null));
	}

	private static Date day(int year, int month, int dayOfMonth) {
		Calendar cal = Calendar.getInstance();
		cal.clear();
		cal.set(year, month, dayOfMonth);
		return cal.getTime();
	}

	private static GlobalBill globalBill(int id, Date admissionDate) {
		Admission admission = new Admission();
		admission.setAdmissionDate(admissionDate);
		GlobalBill gb = new GlobalBill();
		gb.setGlobalBillId(id);
		gb.setAdmission(admission);
		return gb;
	}
}
