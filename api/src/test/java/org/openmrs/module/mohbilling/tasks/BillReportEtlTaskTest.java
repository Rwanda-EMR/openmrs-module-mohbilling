package org.openmrs.module.mohbilling.tasks;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.service.BillingService;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

public class BillReportEtlTaskTest {

	@Test
	public void materializationConfiguration_shouldIncludePrimaryIdentifierAndStartDate() {
		Assert.assertEquals("16:8:start=2026-08-01:ins=:ex=",
				BillReportEtlTask.materializationConfiguration(8, "2026-08-01"));
	}

	@Test
	public void materializationConfiguration_shouldIncludeInsuranceAllowAndDenyLists() {
		Assert.assertEquals("16:8:start=2026-08-01:ins=1,5:ex=5",
				BillReportEtlTask.materializationConfiguration(8, "2026-08-01", "1,5", "5"));
	}

	@Test
	public void normalizeInsuranceIds_shouldSortUniquePositiveIds() {
		Assert.assertEquals("1,5,12", BillReportEtlTask.normalizeInsuranceIds("12, 1,5,5,x,-3,0"));
		Assert.assertEquals("", BillReportEtlTask.normalizeInsuranceIds(" "));
		Assert.assertEquals("", BillReportEtlTask.normalizeInsuranceIds(null));
	}

	@Test
	public void isInsuranceIdAllowed_shouldApplyAllowThenDeny() {
		Set<Integer> allow = BillReportEtlTask.parseInsuranceIdSet("1,5,12");
		Set<Integer> exclude = BillReportEtlTask.parseInsuranceIdSet("5");

		Assert.assertTrue(BillReportEtlTask.isInsuranceIdAllowed(1, allow, exclude));
		Assert.assertTrue(BillReportEtlTask.isInsuranceIdAllowed(12, allow, exclude));
		Assert.assertFalse(BillReportEtlTask.isInsuranceIdAllowed(5, allow, exclude));
		Assert.assertFalse(BillReportEtlTask.isInsuranceIdAllowed(99, allow, exclude));
		Assert.assertFalse(BillReportEtlTask.isInsuranceIdAllowed(null, allow, exclude));

		Assert.assertTrue(BillReportEtlTask.isInsuranceIdAllowed(5, Collections.<Integer>emptySet(),
				Collections.<Integer>emptySet()));
		Assert.assertFalse(BillReportEtlTask.isInsuranceIdAllowed(5, Collections.<Integer>emptySet(), exclude));
		Assert.assertTrue(BillReportEtlTask.isInsuranceIdAllowed(null, Collections.<Integer>emptySet(), exclude));
	}

	@Test
	public void parseStartDate_shouldDefaultToConfiguredFloor() {
		Date start = BillReportEtlTask.parseStartDate(null);
		Assert.assertEquals(BillingConstants.DEFAULT_BILL_REPORT_ETL_START_DATE,
				BillReportEtlTask.formatStartDateKey(start));
	}

	@Test
	public void parseStartDate_shouldAcceptYyyyMmDd() {
		Date start = BillReportEtlTask.parseStartDate("2026-09-15");
		Assert.assertEquals("2026-09-15", BillReportEtlTask.formatStartDateKey(start));
	}

	@Test
	public void laterOf_shouldPreferTheLaterDate() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.AUGUST, 1, 0, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date start = calendar.getTime();
		calendar.add(Calendar.DAY_OF_MONTH, 10);
		Date later = calendar.getTime();

		Assert.assertEquals(later, BillReportEtlTask.laterOf(start, later));
		Assert.assertEquals(later, BillReportEtlTask.laterOf(later, start));
		Assert.assertEquals(start, BillReportEtlTask.laterOf(null, start));
	}

	@Test
	public void calculateRefreshFrom_shouldSubtractOverlapDays() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.OCTOBER, 20, 12, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date latest = calendar.getTime();

		Date refreshFrom = BillReportEtlTask.calculateRefreshFrom(latest, 7);

		calendar.add(Calendar.DAY_OF_MONTH, -7);
		Assert.assertEquals(calendar.getTime(), refreshFrom);
	}

	@Test
	public void calculateRefreshFrom_shouldReturnNullWhenLatestMissing() {
		Assert.assertNull(BillReportEtlTask.calculateRefreshFrom(null, 7));
	}

	@Test
	public void refreshAllInBatches_shouldCommitBoundedAdmissionRangesWithStartDate() {
		List<String> ranges = new ArrayList<String>();
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.AUGUST, 1, 0, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date startDate = calendar.getTime();

		BillingService billingService = (BillingService) Proxy.newProxyInstance(
				BillingService.class.getClassLoader(), new Class<?>[] { BillingService.class },
				(proxy, method, args) -> {
					if ("getMinimumBillReportSourceAdmissionId".equals(method.getName())) {
						Assert.assertEquals(startDate, args[0]);
						return 1;
					}
					if ("getMaximumBillReportSourceAdmissionId".equals(method.getName())) {
						Assert.assertEquals(startDate, args[0]);
						return 10005;
					}
					if ("refreshBillReportEtlByAdmissionIdRange".equals(method.getName())) {
						Assert.assertEquals(startDate, args[2]);
						ranges.add(args[0] + "-" + args[1]);
						return 2;
					}
					throw new UnsupportedOperationException(method.getName());
				});

		int loaded = BillReportEtlTask.refreshAllInBatches(billingService, startDate);

		Assert.assertEquals(42, loaded);
		Assert.assertEquals(21, ranges.size());
		Assert.assertEquals("1-500", ranges.get(0));
		Assert.assertEquals("5001-5500", ranges.get(10));
		Assert.assertEquals("10001-10005", ranges.get(20));
	}

	@Test
	public void refreshAdmissionsWithItemsCreatedOnOrAfter_shouldOnlyRefreshPreFloorAdmissions() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.AUGUST, 1, 0, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date startDate = calendar.getTime();

		Admission july = new Admission();
		july.setAdmissionId(10);
		calendar.set(2026, Calendar.JULY, 15, 0, 0, 0);
		july.setAdmissionDate(calendar.getTime());

		Admission august = new Admission();
		august.setAdmissionId(20);
		calendar.set(2026, Calendar.AUGUST, 5, 0, 0, 0);
		august.setAdmissionDate(calendar.getTime());

		List<Integer> refreshed = new ArrayList<Integer>();
		BillingService billingService = (BillingService) Proxy.newProxyInstance(
				BillingService.class.getClassLoader(), new Class<?>[] { BillingService.class },
				(proxy, method, args) -> {
					if ("getAdmissionsByPatientServiceBillCreatedDate".equals(method.getName())) {
						Assert.assertEquals(startDate, args[0]);
						return Arrays.asList(july, august);
					}
					if ("refreshBillReportEtlForAdmission".equals(method.getName())) {
						refreshed.add((Integer) args[0]);
						return 3;
					}
					throw new UnsupportedOperationException(method.getName());
				});

		int loaded = BillReportEtlTask.refreshAdmissionsWithItemsCreatedOnOrAfter(billingService, startDate);

		Assert.assertEquals(3, loaded);
		Assert.assertEquals(Collections.singletonList(Integer.valueOf(10)), refreshed);
	}

	@Test
	public void refreshAdmissionsWithItemsCreatedOnOrAfter_shouldContinueWhenOneAdmissionFails() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.AUGUST, 1, 0, 0, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date startDate = calendar.getTime();

		Admission broken = new Admission();
		broken.setAdmissionId(11);
		calendar.set(2026, Calendar.JULY, 10, 0, 0, 0);
		broken.setAdmissionDate(calendar.getTime());

		Admission ok = new Admission();
		ok.setAdmissionId(12);
		calendar.set(2026, Calendar.JULY, 20, 0, 0, 0);
		ok.setAdmissionDate(calendar.getTime());

		List<Integer> refreshed = new ArrayList<Integer>();
		BillingService billingService = (BillingService) Proxy.newProxyInstance(
				BillingService.class.getClassLoader(), new Class<?>[] { BillingService.class },
				(proxy, method, args) -> {
					if ("getAdmissionsByPatientServiceBillCreatedDate".equals(method.getName())) {
						return Arrays.asList(broken, ok);
					}
					if ("refreshBillReportEtlForAdmission".equals(method.getName())) {
						Integer admissionId = (Integer) args[0];
						if (Integer.valueOf(11).equals(admissionId)) {
							throw new RuntimeException(
									"No row with the given identifier exists: BillableService#137692");
						}
						refreshed.add(admissionId);
						return 5;
					}
					throw new UnsupportedOperationException(method.getName());
				});

		int loaded = BillReportEtlTask.refreshAdmissionsWithItemsCreatedOnOrAfter(billingService, startDate);

		Assert.assertEquals(5, loaded);
		Assert.assertEquals(Collections.singletonList(Integer.valueOf(12)), refreshed);
	}
}
