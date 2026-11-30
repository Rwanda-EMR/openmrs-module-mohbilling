package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.BillableService;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.PatientServiceBill;

public class BillReportUtilMissingEntityTest {

	@Test
	public void safeInsurance_shouldReturnNullWhenPersistentRowMissing() {
		Insurance missing = new Insurance() {
			@Override
			public Integer getInsuranceId() {
				throw new RuntimeException(
						"No row with the given identifier exists: [org.openmrs.module.mohbilling.model.Insurance#46]");
			}
		};
		Assert.assertNull(BillReportUtil.safeInsurance(missing));
		Assert.assertNull(BillReportUtil.safeInsurance(null));
	}

	@Test
	public void safeInsurance_shouldReturnInsuranceWhenPresent() {
		Insurance ok = new Insurance();
		ok.setInsuranceId(3);
		ok.setName("Mutuelle");
		Assert.assertSame(ok, BillReportUtil.safeInsurance(ok));
	}

	@Test
	public void safeBillableService_shouldReturnNullWhenPersistentRowMissing() {
		PatientServiceBill item = new PatientServiceBill() {
			@Override
			public BillableService getService() {
				return new BillableService() {
					@Override
					public Integer getServiceId() {
						throw new RuntimeException(
								"No row with the given identifier exists: [org.openmrs.module.mohbilling.model.BillableService#137692]");
					}
				};
			}

			@Override
			public Integer getPatientServiceBillId() {
				return 2327183;
			}
		};
		Assert.assertNull(BillReportUtil.safeBillableService(item));
	}
}
