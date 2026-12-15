package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.api.APIException;
import org.openmrs.module.mohbilling.model.CashPayment;
import org.openmrs.module.mohbilling.model.PatientBill;

import java.util.Date;

public class PatientBillUtilIremboLockTest {

	@Test
	public void unlockedBill_shouldAllowEdits() {
		PatientBill bill = new PatientBill();
		Assert.assertNull(PatientBillUtil.getIremboOrPaymentLockReason(bill));
		Assert.assertFalse(PatientBillUtil.isIremboOrPaymentLocked(bill));
		PatientBillUtil.assertEditableForLineChanges(bill);
	}

	@Test
	public void expiredOnly_shouldAllowEdits() {
		PatientBill bill = new PatientBill();
		bill.setTransactionStatus("EXPIRED");
		Assert.assertNull(PatientBillUtil.getIremboOrPaymentLockReason(bill));
	}

	@Test
	public void initiatedAt_shouldLock() {
		PatientBill bill = new PatientBill();
		bill.setInitiatedAt(new Date());
		Assert.assertTrue(PatientBillUtil.isIremboOrPaymentLocked(bill));
		Assert.assertTrue(PatientBillUtil.getIremboOrPaymentLockReason(bill)
				.contains("initiated"));
	}

	@Test
	public void invoiceNumber_shouldLock() {
		PatientBill bill = new PatientBill();
		bill.setInvoiceNumber("886335131029");
		Assert.assertTrue(PatientBillUtil.getIremboOrPaymentLockReason(bill)
				.contains("invoice"));
	}

	@Test
	public void pendingStatus_shouldLock() {
		PatientBill bill = new PatientBill();
		bill.setTransactionStatus("Pending");
		Assert.assertTrue(PatientBillUtil.getIremboOrPaymentLockReason(bill)
				.contains("Pending"));
	}

	@Test
	public void nonVoidedPayment_shouldLock() {
		PatientBill bill = new PatientBill();
		CashPayment payment = new CashPayment();
		payment.setVoided(Boolean.FALSE);
		bill.addBillPayment(payment);
		Assert.assertTrue(PatientBillUtil.getIremboOrPaymentLockReason(bill)
				.contains("payment records"));
	}

	@Test
	public void voidedPaymentOnly_shouldAllowEdits() {
		PatientBill bill = new PatientBill();
		// CashPayment shadows BillPayment.voided; set via Boolean overload on subclass.
		CashPayment payment = new CashPayment();
		payment.setVoided(Boolean.TRUE);
		bill.addBillPayment(payment);
		Assert.assertNull(PatientBillUtil.getIremboOrPaymentLockReason(bill));
	}

	@Test(expected = APIException.class)
	public void assertEditable_shouldThrowWhenLocked() {
		PatientBill bill = new PatientBill();
		bill.setBatchNumber("BATCH-1");
		PatientBillUtil.assertEditableForLineChanges(bill);
	}
}
