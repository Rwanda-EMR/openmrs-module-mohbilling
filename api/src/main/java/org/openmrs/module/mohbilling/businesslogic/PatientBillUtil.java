package org.openmrs.module.mohbilling.businesslogic;

import org.openmrs.api.APIException;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.model.*;
import org.openmrs.module.mohbilling.service.BillingService;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;


/**
 * Helper class to support the Patient Bill domain
 * 
 * The parent class in this domain is PatientBill, and the child classes are
 * BillPayment, and PatientServiceBill.
 * 
 * 
 * @author dthomas
 * 
 */
public class PatientBillUtil {

	/**
	 * Offers the BillingService to be use to talk to the DB
	 * 
	 * @return the BillingService
	 */
	private static BillingService getService() {

		return Context.getService(BillingService.class);
	}

	/**
	 * @param insurance
	 * @param date
	 * @param unitPrice
	 * @param quantity
	 * @return
	 */
	public static BigDecimal calculateTotal(Insurance insurance, Date date,
			BigDecimal unitPrice, BigDecimal quantity) {

		MathContext mc = new MathContext(BigDecimal.ROUND_DOWN);
		BigDecimal rate = BigDecimal.valueOf(insurance.getRateOnDate(date)
				.getRate());

//		BigDecimal qty = (BigDecimal.valueOf(quantity));
		BigDecimal totalAmount = unitPrice.multiply(quantity, mc);

		return (insurance == null) ? totalAmount : totalAmount.multiply(rate,
				mc);
	}
	/**
	 * This should return all paid Bills on a given date (isPaid == true),
	 * otherwise it returns unpaid (isPaid==false)
	 * 
	 * @param isPaid
	 * @return
	 */
	public static List<PatientBill> getPaidBills(Boolean isPaid, Date date) {

		List<PatientBill> bills = new ArrayList<PatientBill>();

		for (PatientBill pb : getService().getAllPatientBills()) {
			if (pb.getIsPaid() == true
					&& pb.getCreatedDate().compareTo(date) == 0) {
				bills.add(pb);
			}
		}
		return bills;
	}
	/**
	 * 
	 * This should return all paid Bills on,before,before a given date or
	 * between two dates (isPaid == true), otherwise it returns unpaid
	 * (isPaid==false)
	 * 
	 * @param isPaid
	 * @param date
	 * @return
	 */
	public static List<PatientBill> getPatientBillsInDates(Date startDate,
			Date endDate) {

		List<PatientBill> bills = new ArrayList<PatientBill>();

		for (PatientBill pb : getService().getAllPatientBills()) {
			if (startDate != null && endDate == null)
				if (pb.getCreatedDate().compareTo(startDate) >= 0)
					bills.add(pb);
			if (startDate == null && endDate != null)
				if (pb.getCreatedDate().compareTo(endDate) <= 0)
					bills.add(pb);
			if (startDate != null && endDate != null)
				if (pb.getCreatedDate().compareTo(startDate) >= 0
						&& pb.getCreatedDate().compareTo(endDate) <= 0)
					bills.add(pb);
		}
		return bills;
	}



	/**
	 * this calculates the total amount of a Patient Bill (taking into
	 * consideration the List of PatientServiceBill and "unitPrice", "quantity"
	 * and "rate" corresponding to each)
	 * 
	 * @param bill
	 * @param insurance
	 */
	public static void calculateBill(PatientBill bill, Insurance insurance) {

		//bill.setAmount(calculateTotalBill(insurance, bill));

		getService().savePatientBill(bill);
	}

	/**
	 * this returns the Total amount due (same as above)
	 * 
	 * @param insurance
	 * @param bill
	 * @return
	 */
	public static BigDecimal calculateTotalBill(Insurance insurance, Consommation consom) {

		BigDecimal amount = new BigDecimal(0);
		MathContext mc = new MathContext(BigDecimal.ROUND_DOWN);

		// The valid Rate for the entered Insurance company
		InsuranceRate validRate = insurance.getRateOnDate(new Date());

		for (PatientServiceBill psb : consom.getBillItems()) {

			amount.add(
					psb.getUnitPrice().multiply((psb.getQuantity()), mc), mc);
		}

		// This returned amount is the one the patient pays (It may change to
		// the total amount without applying the Insurance rate)
		return amount.multiply(BigDecimal.valueOf(validRate.getRate()), mc);
	}

	/**
	 * Creates a PatientBill object and saves it in the DB
	 * 
	 * @param bill
	 *            the PatientBill to be saved
	 * @return bill the PatientBill that has been saved
	 */
	public static PatientBill savePatientBill(PatientBill bill) {

		if (bill != null) {
			getService().savePatientBill(bill);
			return bill;
		}

		return null;
	}
	/**
	 * create insurance bill and then save it to the DB
	 * @param totalAmount for all bill items before appling flat fees
	 * @param ip that holds the insurance upon which the amount will be calculated
	 * @return PatientBill
	 */
	public static PatientBill createPatientBill(BigDecimal totalAmount,InsurancePolicy ip){
		BigDecimal[] shares = ConsommationUtil.splitShares(totalAmount, ip);
		PatientBill pb = new PatientBill();
		pb.setAmount(shares[0]);
		pb.setCreatedDate(new Date());
		pb.setCreator(Context.getAuthenticatedUser());
		pb.setVoided(false);
		return savePatientBill(pb);
	}
	public static PatientBill createPatientBillWithMoMoRequestToPay(BigDecimal totalAmount,InsurancePolicy ip,String phoneNumber,String referenceId){
		BigDecimal[] shares = ConsommationUtil.splitShares(totalAmount, ip);
		PatientBill pb = new PatientBill();
		pb.setAmount(shares[0]);
		pb.setCreatedDate(new Date());
		pb.setCreator(Context.getAuthenticatedUser());
		pb.setVoided(false);
		pb.setPhoneNumber(phoneNumber);
		pb.setReferenceId(referenceId);
		return savePatientBill(pb);
	}
	

	/**
	 * Creates a BillPayment object and saves it in the DB through PatientBill
	 * which is its parent
	 * 
	 * @param payment
	 *            the BillPayment to be saved
	 * @return payment the BillPayment that has been saved
	 */
	public static BillPayment createBillPayment(BillPayment payment) {

		PatientBill bill = new PatientBill();

		if (payment != null) {
			payment.setVoided(false);
			payment.setCreatedDate(new Date());
			payment.setCreator(Context.getAuthenticatedUser());
			bill = payment.getPatientBill();
			bill.addBillPayment(payment);
			bill.setIsPaid(true);
			bill.setPaymentConfirmed(true);
			bill.setPaymentConfirmedDate(new Date());
			bill.setPaymentConfirmedBy(Context.getAuthenticatedUser());
			getService().savePatientBill(bill);
			return payment;
		}

		return null;
	}

	

	/**
	 * Refunds Patient Bill: When the patient pays for some service, it may
	 * happen that the service is not available at the moment, so this requires
	 * that s/he comes back to the billing desk and ask for refund. This will be
	 * processed by removing those Billable Service from the list of the
	 * services s/he got, and the corresponding amount will be deducted from the
	 * general Total Bill.
	 * 
	 * @param bill
	 *            the one to be refunded
	 * @param services
	 *            the ones to be removed
	 * @return the refunded/updated bill
	 */
	public static PatientBill refundPatientBill(PatientBill bill,
			List<PatientServiceBill> services) {

		for (PatientServiceBill psb : services) {
			//bill.removeBillItem(psb);
		}

		return bill;
	}

	/**
	 * Gets the PatientBill by billId
	 * 
	 * @param billId
	 *            the one to be matched
	 * @return the PatientBill that matches the provided billId
	 */
	public static PatientBill getPatientBillById(Integer billId) {

		return getService().getPatientBill(billId);
	}

	/**
	 * Gets Bills by a given Period
	 * 
	 * @param startDate
	 *            the starting period
	 * @param endDate
	 *            the ending period
	 * @return bills as a list of all matched bills
	 */
	public static List<PatientBill> getBillsByPeriod(Date startDate,
			Date endDate) {

		List<PatientBill> bills = null;

		if (startDate != null && endDate != null) {

			bills = new ArrayList<PatientBill>();

			for (PatientBill bill : getService().getAllPatientBills()) {
				if (bill.getCreatedDate().compareTo(startDate) >= 0
						&& bill.getCreatedDate().compareTo(endDate) <= 0) {
					bills.add(bill);
				}
			}
		}

		return bills;
	}
	public static CashPayment createCashPayment(CashPayment cashPayment){
		
		getService().saveCashPayment(cashPayment);		
		
		return cashPayment;
		
	}
	public static DepositPayment createDepositPayment(DepositPayment depositPayment){
		getService().saveDepositPayment(depositPayment);
		return depositPayment;
	}

	/**
	 * True once Irembo Pay was initiated (or the bill is paid/confirmed), so line
	 * add/edit/void must be blocked in application code. EXPIRED with cleared
	 * invoice fields does not lock. Raw SQL is unaffected.
	 */
	public static boolean isIremboOrPaymentLocked(PatientBill bill) {
		return getIremboOrPaymentLockReason(bill) != null;
	}

	/**
	 * @return human-readable lock reason, or null when edits are allowed
	 */
	public static String getIremboOrPaymentLockReason(PatientBill bill) {
		if (bill == null) {
			return null;
		}
		if (Boolean.TRUE.equals(bill.getIsPaid()) || bill.isPaymentConfirmed()) {
			return "bill is already paid/confirmed";
		}
		if (hasText(bill.getInvoiceNumber())) {
			return "Irembo invoice already exists (" + bill.getInvoiceNumber().trim() + ")";
		}
		if (hasText(bill.getBatchNumber())) {
			return "Irembo batch already exists (" + bill.getBatchNumber().trim() + ")";
		}
		if (bill.getInitiatedAt() != null) {
			return "Irembo Pay was already initiated";
		}
		if (hasText(bill.getPaymentLinkUrl())) {
			return "Irembo payment link already exists";
		}
		if (hasText(bill.getPaymentReference())) {
			return "Irembo/payment reference already exists";
		}
		String status = bill.getTransactionStatus();
		if (hasText(status) && !"EXPIRED".equalsIgnoreCase(status.trim())) {
			return "Irembo transaction status is " + status.trim();
		}
		if (hasNonVoidedPayment(bill)) {
			return "payment records already exist";
		}
		return null;
	}

	/**
	 * @return reason when the Global Bill is recovery-locked, else null
	 */
	public static String getRecoveryLockReason(GlobalBill globalBill) {
		if (globalBill != null && globalBill.isRecoveryLocked()) {
			return "global bill is recovery-locked for verification";
		}
		return null;
	}

	/**
	 * Resolves the parent Global Bill via consommation when needed.
	 */
	public static String getRecoveryLockReason(PatientBill bill) {
		if (bill == null) {
			return null;
		}
		try {
			Consommation consommation = getService().getConsommationByPatientBill(bill);
			if (consommation != null) {
				return getRecoveryLockReason(consommation.getGlobalBill());
			}
		}
		catch (Throwable ignore) {
			// Bill may not yet be linked, or OpenMRS Context may be unavailable in unit tests.
		}
		return null;
	}

	public static boolean isRecoveryLocked(PatientBill bill) {
		return getRecoveryLockReason(bill) != null;
	}

	public static String getLineEditLockReason(PatientBill bill) {
		return getLineEditLockReason(bill, null);
	}

	public static String getLineEditLockReason(PatientBill bill, GlobalBill globalBill) {
		String iremboReason = getIremboOrPaymentLockReason(bill);
		if (iremboReason != null) {
			return iremboReason;
		}
		String recoveryReason = getRecoveryLockReason(globalBill);
		if (recoveryReason != null) {
			return recoveryReason;
		}
		if (globalBill == null) {
			return getRecoveryLockReason(bill);
		}
		return null;
	}

	/**
	 * Throws if the bill is locked against line add/edit/void.
	 */
	public static void assertEditableForLineChanges(PatientBill bill) {
		assertEditableForLineChanges(bill, null);
	}

	public static void assertEditableForLineChanges(PatientBill bill, GlobalBill globalBill) {
		String reason = getLineEditLockReason(bill, globalBill);
		if (reason != null) {
			throw new APIException("Cannot edit or void bill lines: " + reason);
		}
	}

	private static boolean hasNonVoidedPayment(PatientBill bill) {
		if (bill.getPayments() == null || bill.getPayments().isEmpty()) {
			return false;
		}
		for (BillPayment payment : bill.getPayments()) {
			if (payment != null && (payment.getVoided() == null || !Boolean.TRUE.equals(payment.getVoided()))) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasText(String value) {
		return value != null && !value.trim().isEmpty();
	}

}
