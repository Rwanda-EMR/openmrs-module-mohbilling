package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.api.APIException;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.PatientBill;

public class PatientBillUtilRecoveryLockTest {

	@Test
	public void unlockedGlobalBill_shouldAllowEdits() {
		GlobalBill globalBill = new GlobalBill();
		globalBill.setRecoveryLocked(Boolean.FALSE);
		Assert.assertNull(PatientBillUtil.getRecoveryLockReason(globalBill));
		PatientBillUtil.assertEditableForLineChanges(new PatientBill(), globalBill);
	}

	@Test
	public void recoveryLockedGlobalBill_shouldReportReason() {
		GlobalBill globalBill = new GlobalBill();
		globalBill.setRecoveryLocked(Boolean.TRUE);
		Assert.assertTrue(PatientBillUtil.getRecoveryLockReason(globalBill)
				.contains("recovery-locked"));
		Assert.assertTrue(PatientBillUtil.getLineEditLockReason(new PatientBill(), globalBill)
				.contains("recovery-locked"));
	}

	@Test(expected = APIException.class)
	public void assertEditable_shouldThrowWhenRecoveryLocked() {
		GlobalBill globalBill = new GlobalBill();
		globalBill.setRecoveryLocked(Boolean.TRUE);
		PatientBillUtil.assertEditableForLineChanges(new PatientBill(), globalBill);
	}
}
