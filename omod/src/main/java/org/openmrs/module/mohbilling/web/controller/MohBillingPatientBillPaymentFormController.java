package org.openmrs.module.mohbilling.web.controller;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.PersonAttribute;
import org.openmrs.PersonAttributeType;
import org.openmrs.User;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.AdmissionUtil;
import org.openmrs.module.mohbilling.businesslogic.BillPaymentUtil;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.businesslogic.ConsommationUtil;
import org.openmrs.module.mohbilling.businesslogic.GlobalBillUtil;
import org.openmrs.module.mohbilling.businesslogic.InsuranceBillUtil;
import org.openmrs.module.mohbilling.businesslogic.InsurancePolicyUtil;
import org.openmrs.module.mohbilling.businesslogic.PatientAccountUtil;
import org.openmrs.module.mohbilling.businesslogic.PatientBillUtil;
import org.openmrs.module.mohbilling.model.BillPayment;
import org.openmrs.module.mohbilling.model.BillableService;
import org.openmrs.module.mohbilling.model.Beneficiary;
import org.openmrs.module.mohbilling.model.CashPayment;
import org.openmrs.module.mohbilling.model.Consommation;
import org.openmrs.module.mohbilling.model.DepositPayment;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.InsuranceBill;
import org.openmrs.module.mohbilling.model.InsurancePolicy;
import org.openmrs.module.mohbilling.model.InsuranceRate;
import org.openmrs.module.mohbilling.model.PaidServiceBill;
import org.openmrs.module.mohbilling.model.PatientAccount;
import org.openmrs.module.mohbilling.model.PatientBill;
import org.openmrs.module.mohbilling.model.PatientServiceBill;
import org.openmrs.module.mohbilling.model.ThirdParty;
import org.openmrs.module.mohbilling.model.Transaction;
import org.openmrs.module.mohbilling.GlobalPropertyConfig;
import org.openmrs.module.mohbilling.irembo.util.IremboPayInitiationResult;
import org.openmrs.module.mohbilling.irembo.util.IremboPayLogUtil;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.web.WebConstants;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.ParameterizableViewController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author rbcemr
 */
public class MohBillingPatientBillPaymentFormController extends
		ParameterizableViewController {

	/** Logger for this class and subclasses */
	protected final Log log = LogFactory.getLog(getClass());

	@Override
	@RequestMapping(value = "module/mohbilling/patientBillPayment.form", method = RequestMethod.POST)
	protected ModelAndView handleRequestInternal(HttpServletRequest request,
												 HttpServletResponse response) throws Exception {

		ModelAndView mav = new ModelAndView();
		mav.setViewName(getViewName());
		BillPayment payment = null;

/*		if(request.getParameter("refundId")!=null){
			PaymentRefund refund = PaymentRefundUtil.getRefundById(Integer.valueOf(request.getParameter("refundId")));
			//BillPaymentUtil.updatePaymentAfterRefund(request, refund);
		}*/


		if (request.getParameter("save") != null ){
			if (request.getParameter("billTransferItems") != null ){
				payment = handleBillTransferItems(request);
				mav.addObject("payment",payment);
			}else {
				payment = handleSavePatientBillPayment(request);
				mav.addObject("payment", payment);
			}
		}
		if (request.getParameter("billTransfer") != null ){
			payment = handlebillTransfer(request);
			mav.addObject("payment",payment);
		}

		try{
			Consommation consommation = null;
			List<Consommation> consommations = null;

			consommation = Context.getService(BillingService.class).getConsommation(
					Integer.parseInt(request.getParameter("consommationId")));
			System.out.println("Allllllllll Itemsssssssssssss sizeeeeeeeeeeeee:"+consommation.getBillItems().size());

			consommations = ConsommationUtil.getConsommationsByBeneficiary(consommation.getBeneficiary());

			mav.addObject("consommation", consommation);
			mav.addObject("consommations", consommations);
			mav.addObject("beneficiary", consommation.getBeneficiary());


			InsurancePolicy ip = consommation.getBeneficiary().getInsurancePolicy();
			mav.addObject("insurancePolicy", ip);

			// check the validity of the insurancePolicy for today
			Date today = new Date();
			boolean startValid = ip.getCoverageStartDate().getTime() <= today.getTime();
			boolean expireValid = ip.getExpirationDate() == null || ip.getExpirationDate().getTime() <= today.getTime();
			mav.addObject("valid", startValid && expireValid);
			mav.addObject("todayDate", today);
			mav.addObject("authUser", Context.getAuthenticatedUser());
			mav.addObject("patientAccount", PatientAccountUtil.getPatientAccountByPatient(consommation.getBeneficiary().getPatient()));
			mav.addObject("iremboPayEnabled", isIremboPayEnabled());
			mav.addObject("iremboPhoneNumber", resolveIremboPhoneNumber(consommation));
			mav.addObject("billEditLocked",
					PatientBillUtil.isIremboOrPaymentLocked(consommation.getPatientBill()));

		} catch (Exception e) {
			log.error(">>>>MOH>>BILLING>> " + e.getMessage());
			e.printStackTrace();
			//return new ModelAndView(new RedirectView("patientSearchBill.form"));
		}


		return mav;
	}
	/**
	 * @param request
	 * @return
	 */
	private BillPayment handleSavePatientBillPayment(HttpServletRequest request) {

		BillPayment billPayment = null;
		DateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		try {
			Consommation consommation = ConsommationUtil.getConsommation(Integer.parseInt(request.getParameter("consommationId")));
			PatientBill pb =consommation.getPatientBill();

			//edit existing payment
			if(request.getParameter("newAmount")!=null && !request.getParameter("newAmount").equals("")){

				billPayment = BillPaymentUtil.getBillPaymentById(Integer.valueOf(request.getParameter("paymentId")));
				BigDecimal newAmount  = new BigDecimal(Double.valueOf(request.getParameter("newAmount")));
				billPayment.setVoided(true);
				billPayment.setVoidedBy(Context.getAuthenticatedUser());
				billPayment.setVoidedDate(new Date());
				billPayment.setVoidReason("Typing Error");
				Context.getService(BillingService.class).saveBillPayment(billPayment);

				BillPayment cpyPay = new BillPayment();
				cpyPay.setCollector(billPayment.getCollector());
				cpyPay.setDateReceived(billPayment.getDateReceived());
				cpyPay.setPatientBill(billPayment.getPatientBill());
				cpyPay.setCreatedDate(billPayment.getCreatedDate());
				cpyPay.setCreator(billPayment.getCreator());
				cpyPay.setAmountPaid(newAmount);
				if (billPayment.getPatientBill() != null) {
					cpyPay.setInvoiceNumber(billPayment.getPatientBill().getInvoiceNumber());
					cpyPay.setPaymentReference(billPayment.getPaymentReference());
				}
				Context.getService(BillingService.class).saveBillPayment(cpyPay);


				List<PaidServiceBill> paidItems = BillPaymentUtil.getPaidItemsByBillPayment(billPayment);

				//recreate services which has been paid
				for (PaidServiceBill oldPaidSb : paidItems) {
					PaidServiceBill newPaidService = new PaidServiceBill();
					newPaidService.setBillItem(oldPaidSb.getBillItem());
					newPaidService.setPaidQty(oldPaidSb.getPaidQty());
					newPaidService.setBillPayment(cpyPay);
					newPaidService.setCreator(oldPaidSb.getCreator());
					newPaidService.setCreatedDate(oldPaidSb.getCreatedDate());
					newPaidService.setVoided(false);
					BillPaymentUtil.createPaidServiceBill(newPaidService);
				}

				//void services which has been paid before
				for (PaidServiceBill oldPaidSb : paidItems) {
					oldPaidSb.setVoided(true);
					oldPaidSb.setVoidedBy(Context.getAuthenticatedUser());
					oldPaidSb.setVoidedDate(new Date());
					oldPaidSb.setVoidReason("Typing Error");
					BillPaymentUtil.createPaidServiceBill(oldPaidSb);
				}
			}


			/**
			 * We need to add both Patient Due amount and amount paid by
			 * third part
			 */

			else{
				billPayment=new BillPayment();
				billPayment.setInvoiceNumber(pb.getInvoiceNumber());
				billPayment.setCollector(Context.getAuthenticatedUser());
	/*			billPayment.setDateReceived(Context.getDateFormat().parse(
						request.getParameter("dateBillReceived")));*/
				billPayment.setDateReceived(new Date());
				/*log.info("HHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHH "+Context.getDateFormat().parse(
						request.getParameter("dateBillReceived")));*/
				billPayment.setPatientBill(pb);
				billPayment.setCreatedDate(new Date());
				billPayment.setCreator(Context.getAuthenticatedUser());
				//bp = PatientBillUtil.createBillPayment(bp);

					//mark as paid all  selected items for payment purpose

					if(request.getParameter("iremboPayment")!=null){
						if (!isIremboPayEnabled()) {
							IremboPayLogUtil.logFailure(log, "UI_INIT",
									"Irembo Pay is not enabled, patientBillId=" + pb.getPatientBillId());
							request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
									"Irembo Pay is not enabled.");
							return null;
						}
						if (Boolean.TRUE.equals(pb.getIsPaid()) || pb.isPaymentConfirmed()) {
							IremboPayLogUtil.logFailure(log, "UI_INIT",
									"bill already paid, patientBillId=" + pb.getPatientBillId());
							request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
									"This bill is already paid.");
							return null;
						}
						if (pb.getInvoiceNumber() != null && !pb.getInvoiceNumber().trim().isEmpty()
								&& (pb.getTransactionStatus() == null || !"EXPIRED".equalsIgnoreCase(pb.getTransactionStatus()))) {
							IremboPayLogUtil.logFailure(log, "UI_INIT",
									"invoice already exists, patientBillId=" + pb.getPatientBillId()
											+ ", invoiceNumber=" + pb.getInvoiceNumber());
							request.getSession().setAttribute(WebConstants.OPENMRS_MSG_ATTR,
									"Irembo Pay invoice already exists: " + pb.getInvoiceNumber());
							return null;
						}
						String phoneNumber = request.getParameter("iremboPhoneNumber");
						if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
							IremboPayLogUtil.logFailure(log, "UI_INIT",
									"phone number required, patientBillId=" + pb.getPatientBillId());
							request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
									"Phone number is required for Irembo Pay.");
							return null;
						}
						IremboPayInitiationResult initiationResult = Context.getService(BillingService.class)
								.initIremboPayWithResult(consommation.getBeneficiary().getPatient(), pb,
										phoneNumber.trim());
						if (!initiationResult.isSuccess()) {
							IremboPayLogUtil.logFailure(log,
									initiationResult.getFailedStep() != null
											? initiationResult.getFailedStep().name() : "UI_INIT",
									"Irembo Pay initiation failed for patientBillId=" + pb.getPatientBillId()
											+ ", message=" + initiationResult.getUserFacingMessage());
							request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
									initiationResult.getUserFacingMessage());
							return null;
						}
						request.getSession().setAttribute(WebConstants.OPENMRS_MSG_ATTR,
								"Irembo Pay request has been sent to patient on phone number " + phoneNumber.trim()
										+ " !");
						return null;
					}

					if(request.getParameter("cashPayment")!=null){
						billPayment.setAmountPaid(BigDecimal.valueOf(Double.parseDouble(request
							.getParameter("receivedCash"))));
					//create cashPayment
					CashPayment cp =new CashPayment(billPayment);
					setParams(cp, Context.getAuthenticatedUser(), false, new Date());

					cp = PatientBillUtil.createCashPayment(cp);
					billPayment =cp;
					createPaidServiceBill(request, consommation, cp);

	                System.out.println("From Paymenttttttttttttttttt1:"+pb.getAmountPaid());
					System.out.println("From patient billlllllllllll1:"+pb.getAmount());


					if (pb.getAmountPaid().doubleValue() == pb.getAmount().doubleValue()){
						pb.setIsPaid(true);
						pb.setPaymentConfirmed(true);
						pb.setPaymentConfirmedDate(new Date());
						pb.setPaymentConfirmedBy(Context.getAuthenticatedUser());
						System.out.println("Inside1");
						pb=PatientBillUtil.savePatientBill(pb);
					}



					request.getSession().setAttribute(WebConstants.OPENMRS_MSG_ATTR,
							"The Bill Payment with cash has been saved successfully !");
				}

				if(request.getParameter("depositPayment")!=null){
					BigDecimal deductedAmount = BigDecimal.valueOf(Double.parseDouble(request.getParameter("deductedAmount")));
					PatientAccount patientAccount = PatientAccountUtil.getPatientAccountByPatient(consommation.getBeneficiary().getPatient());
					//create deposit payment
					if(deductedAmount.compareTo(patientAccount.getBalance())==-1){
						//update the patient account balance
						patientAccount.setBalance(patientAccount.getBalance().subtract(deductedAmount));

						//create transaction
						Transaction transaction = PatientAccountUtil.createTransaction(deductedAmount.negate(), new Date(), new Date(), Context.getAuthenticatedUser(), patientAccount, "Bill Payment", Context.getAuthenticatedUser());

						billPayment.setAmountPaid(deductedAmount);
						DepositPayment dp = new DepositPayment(billPayment);

						setParams(dp, Context.getAuthenticatedUser(), false, new Date());
						dp.setTransaction(transaction);

						dp = PatientBillUtil.createDepositPayment(dp);
						createPaidServiceBill(request, consommation, dp);

						billPayment = dp;

						System.out.println("From Paymenttttttttttttttttt2:"+consommation.getPatientBill().getAmountPaid());
						System.out.println("From patient billlllllllllll2:"+consommation.getPatientBill().getAmount());

						if (consommation.getPatientBill().getAmountPaid().doubleValue()==consommation.getPatientBill().getAmount().doubleValue()){
							pb.setIsPaid(true);
							pb.setPaymentConfirmed(true);
							pb.setPaymentConfirmedDate(new Date());
							pb.setPaymentConfirmedBy(Context.getAuthenticatedUser());
							pb=PatientBillUtil.savePatientBill(pb);
						}
						request.getSession().setAttribute(
								WebConstants.OPENMRS_MSG_ATTR,
								"The Bill Payment with deposit has been saved successfully !");
					}
					else
						request.getSession().setAttribute(
								WebConstants.OPENMRS_ERROR_ATTR,
								"The Bill Payment is not saved. No sufficient balance !");
				}
			}

			return billPayment;
		} catch (Exception e) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"The Bill Payment has not been saved !");
			log.error("" + e.getMessage());
			e.printStackTrace();

			return null;
		}
	}


	public void createPaidServiceBill(HttpServletRequest request,Consommation consommation, BillPayment bp){

		Map<String, String[]> parameterMap = request.getParameterMap();

		for (String  parameterName : parameterMap.keySet()) {

			if (!parameterName.startsWith("item-")) {
				continue;
			}
			PaidServiceBill paidSb = new PaidServiceBill();
			String[] splittedParameterName = parameterName.split("-");
			String psbIdStr = splittedParameterName[2];
			//String psbIdStr = request.getParameter(parameterName);
			Integer  patientServiceBillId = Integer.parseInt(psbIdStr);
			PatientServiceBill psb  = ConsommationUtil.getPatientServiceBill(patientServiceBillId);


			paidSb.setBillItem(psb);

			BigDecimal paidQuantity = new BigDecimal(Double.valueOf(request.getParameter("paidQty_"+psb.getPatientServiceBillId())));
			paidSb.setPaidQty(paidQuantity);
			paidSb.setBillPayment(bp);
			paidSb.setCreator(Context.getAuthenticatedUser());
			paidSb.setCreatedDate(new Date());
			paidSb.setVoided(false);
			BillPaymentUtil.createPaidServiceBill(paidSb);

			BigDecimal totalQtyPaid=paidQuantity;
			if(psb.getPaidQuantity()!=null)
				totalQtyPaid = psb.getPaidQuantity().add(paidQuantity);

			//if paid,then update patientservicebill as paid
			psb.setPaid(true);
			psb.setPaidQuantity(totalQtyPaid);
			ConsommationUtil.createPatientServiceBill(psb);
		}


	}
	public void setParams(BillPayment payment,User creator,Boolean voided,Date createdDate){
		payment.setCreator(Context.getAuthenticatedUser());
		payment.setVoided(false);
		payment.setCreatedDate(new Date());
	}

	private boolean isIremboPayEnabled() {
		String enabled = Context.getAdministrationService()
				.getGlobalProperty("mohbilling.irembopay_enabled", "false");
		return "true".equalsIgnoreCase(enabled);
	}

	private String resolveIremboPhoneNumber(Consommation consommation) {
		if (!GlobalPropertyConfig.isIremboAutoPhoneNumberEnabled()) {
			return "";
		}
		if (consommation == null || consommation.getPatientBill() == null) {
			return "";
		}
		PatientBill patientBill = consommation.getPatientBill();
		if (patientBill.getPhoneNumber() != null && !patientBill.getPhoneNumber().trim().isEmpty()) {
			return patientBill.getPhoneNumber().trim();
		}
		try {
			String phoneAttributeType = Context.getAdministrationService()
					.getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_PHONENUMBER_PERSONAL_ATTRIBUTE);
			if (phoneAttributeType == null || phoneAttributeType.trim().isEmpty()
					|| consommation.getBeneficiary() == null
					|| consommation.getBeneficiary().getPatient() == null
					|| consommation.getBeneficiary().getPatient().getPerson() == null) {
				return "";
			}
			PersonAttributeType attrType = Context.getPersonService()
					.getPersonAttributeType(Integer.valueOf(phoneAttributeType.trim()));
			if (attrType == null) {
				return "";
			}
			PersonAttribute attr = consommation.getBeneficiary().getPatient().getPerson().getAttribute(attrType);
			return attr == null || attr.getValue() == null ? "" : attr.getValue().trim();
		} catch (Exception e) {
			IremboPayLogUtil.logFailure(log, "UI_INIT", "unable to resolve Irembo Pay phone number", e);
			return "";
		}
	}


	private BillPayment handlebillTransfer(HttpServletRequest request) {
		Consommation consommation = ConsommationUtil.getConsommation(Integer.parseInt(request.getParameter("consommationId")));
		PatientBill oldPatientBill = consommation.getPatientBill();
		String transferLock = PatientBillUtil.getIremboOrPaymentLockReason(oldPatientBill);
		if (transferLock != null) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Bill transfer not allowed: " + transferLock + ".");
			return null;
		}
		InsuranceBill oldInsuranceBill = consommation.getInsuranceBill();
		Set<PatientServiceBill> servicesBill = consommation.getBillItems();
		String newCardNumber = request.getParameter("newCardNumber");
		Beneficiary newBeneficiary = InsurancePolicyUtil.getBeneficiaryByPolicyIdNo(newCardNumber);

		if (newBeneficiary != null && newBeneficiary.getInsurancePolicy() != null) {
			InsurancePolicy newInsurancePolicy = newBeneficiary.getInsurancePolicy();
			BillingService billingService = Context.getService(BillingService.class);
			GlobalBill gb = billingService.getOpenGlobalBillByInsuranceCardNo(newInsurancePolicy.getInsuranceCardNo());

			if (gb != null) {
				Map<PatientServiceBill, BillableService> transferredServices = new HashMap<PatientServiceBill, BillableService>();
				BigDecimal oldTotalAmount = BigDecimal.ZERO;
				BigDecimal newTotalAmount = BigDecimal.ZERO;

				// Resolve every target price before changing or saving any part of the bill.
				for (PatientServiceBill serviceBill : servicesBill) {
					if (Boolean.TRUE.equals(serviceBill.getVoided())) {
						continue;
					}
					BillableService transferredService = billingService.getBillableServiceByConcept(
							serviceBill.getService().getFacilityServicePrice(), newInsurancePolicy.getInsurance());
					if (transferredService == null || transferredService.getMaximaToPay() == null) {
						String serviceName = serviceBill.getService().getFacilityServicePrice().getName();
						request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
								"Bill transfer failed: no Unit Price is configured for " + serviceName
										+ " under " + newInsurancePolicy.getInsurance().getName() + ".");
						return null;
					}

					BigDecimal quantity = serviceBill.getQuantity();
					oldTotalAmount = oldTotalAmount.add(quantity.multiply(serviceBill.getUnitPrice()));
					newTotalAmount = newTotalAmount.add(quantity.multiply(transferredService.getMaximaToPay()));
					transferredServices.put(serviceBill, transferredService);
				}

				PatientBill pb = PatientBillUtil.createPatientBill(newTotalAmount, newInsurancePolicy);
				InsuranceBill ib = InsuranceBillUtil.createInsuranceBill(newInsurancePolicy.getInsurance(), newTotalAmount);

				GlobalBill oldGb = consommation.getGlobalBill();
				for (Map.Entry<PatientServiceBill, BillableService> entry : transferredServices.entrySet()) {
					PatientServiceBill serviceBill = entry.getKey();
					BillableService transferredService = entry.getValue();
					serviceBill.setService(transferredService);
					serviceBill.setUnitPrice(transferredService.getMaximaToPay());
				}

				// Keep Bill Report attribution aligned with source: target open admission inherits
				// the source admission date (item created_date is intentionally unchanged).
				AdmissionUtil.alignTargetAdmissionDateToSource(oldGb, gb);

				consommation.setBeneficiary(newBeneficiary);
				consommation.setGlobalBill(gb);
				consommation.setPatientBill(pb);
				consommation.setInsuranceBill(ib);

				ConsommationUtil.saveConsommation(consommation);
				voidTransferredBills(oldPatientBill, oldInsuranceBill, newCardNumber);

				if (oldGb.getGlobalBillId().equals(gb.getGlobalBillId())) {
					gb.setGlobalAmount(gb.getGlobalAmount().subtract(oldTotalAmount).add(newTotalAmount));
					GlobalBillUtil.saveGlobalBill(gb);
				} else {
					gb.setGlobalAmount(gb.getGlobalAmount().add(newTotalAmount));
					GlobalBillUtil.saveGlobalBill(gb);
					oldGb.setGlobalAmount(oldGb.getGlobalAmount().subtract(oldTotalAmount));
					GlobalBillUtil.saveGlobalBill(oldGb);
				}

				request.getSession().setAttribute(WebConstants.OPENMRS_MSG_ATTR,
						"Bill transfer has been saved with the Unit Prices for "
								+ newInsurancePolicy.getInsurance().getName() + ".");
			} else {
				// alert on no Admission opened
				request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
						"No admission opened by using " + newCardNumber);
			}
		} else {
			// alert on ipCardNumber invalid
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					newCardNumber + " is invalid, Please check it again");
		}
		return null;
	}

	private void voidTransferredBills(PatientBill patientBill, InsuranceBill insuranceBill,
			String newCardNumber) {
		User voidedBy = Context.getAuthenticatedUser();
		Date voidedDate = new Date();
		String voidReason = "Bill transferred to policy number " + newCardNumber;

		if (patientBill != null) {
			patientBill.setVoided(true);
			patientBill.setVoidedBy(voidedBy);
			patientBill.setVoidedDate(voidedDate);
			patientBill.setVoidReason(voidReason);
			PatientBillUtil.savePatientBill(patientBill);
		}

		if (insuranceBill != null) {
			insuranceBill.setVoided(true);
			insuranceBill.setVoidedBy(voidedBy);
			insuranceBill.setVoidedDate(voidedDate);
			insuranceBill.setVoidReason(voidReason);
			InsuranceBillUtil.saveInsuranceBill(insuranceBill);
		}
	}

	//=====================================================
	private BillPayment handleBillTransferItems(HttpServletRequest request) {
		Consommation sourceConsommation = ConsommationUtil.getConsommation(
				Integer.parseInt(request.getParameter("consommationId")));
		String itemTransferLock = PatientBillUtil.getIremboOrPaymentLockReason(
				sourceConsommation != null ? sourceConsommation.getPatientBill() : null);
		if (itemTransferLock != null) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Item transfer not allowed: " + itemTransferLock + ".");
			return null;
		}

		Map<String, String[]> parameterMap = request.getParameterMap();
		int lastNoneCons=0;
		for (String  parameterName : parameterMap.keySet()) {

			if (!parameterName.startsWith("item-")) {
				continue;
			}
			PaidServiceBill paidSb = new PaidServiceBill();
			String[] splittedParameterName = parameterName.split("-");
			String psbIdStr = splittedParameterName[2];
			//String psbIdStr = request.getParameter(parameterName);
			Integer  patientServiceBillId = Integer.parseInt(psbIdStr);

			if (request.getParameter("privateCardNumber") !="" && request.getParameter("privateCardNumber") !=null && Context.getService(BillingService.class).getInsurancePolicyByCardNo(request.getParameter("privateCardNumber")).getInsurance().getCategory().equals("NONE")) {

				InsurancePolicy insurancePolicy=Context.getService(BillingService.class).getInsurancePolicyByCardNo(request.getParameter("privateCardNumber"));
				List<GlobalBill> globalBills=GlobalBillUtil.getGlobalBillsByInsurancePolicy(insurancePolicy);
				List<Integer> globalBillsInt=new ArrayList<Integer>();
				for (GlobalBill gb:globalBills) {
					globalBillsInt.add(gb.getGlobalBillId());
				}
				List<Integer> sortedGB = globalBillsInt.stream().sorted().collect(Collectors.toList());
				List<Consommation> consommations= ConsommationUtil.getConsommationsByGlobalBill(GlobalBillUtil.getGlobalBill(sortedGB.get(sortedGB.size()-1)));
				List<Integer> consInt=new ArrayList<Integer>();
				for (Consommation cs:consommations) {
					consInt.add(cs.getConsommationId());
				}
				List<Integer> sortedconsInt = consInt.stream().sorted().collect(Collectors.toList());
				//System.out.println("Last Consssssssssssssssssssssssssssssssssssssssss: "+sortedconsInt.get(sortedconsInt.size()-1));
				lastNoneCons=sortedconsInt.get(sortedconsInt.size()-1);
					}
			PatientServiceBill psb  = ConsommationUtil.getPatientServiceBill(patientServiceBillId);
			Consommation oldCons=psb.getConsommation();
			System.out.println("Consommantion Olddddddddddddddddddddddddddd: "+oldCons.getConsommationId());
			PatientServiceBill psbOld=psb;
			psb.getService().getFacilityServicePrice().getName();
			//System.out.println("checkedddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd: "+psb.getService().getFacilityServicePrice().getName() );
			Consommation noneCons=ConsommationUtil.getConsommation(lastNoneCons);
			System.out.println("Consommantion Newwwwwwwwwwwwwwwwwwwwwwwwwwwwwww: "+noneCons.getConsommationId());
			AdmissionUtil.alignTargetAdmissionDateToSource(oldCons.getGlobalBill(), noneCons.getGlobalBill());
			psb.setConsommation(ConsommationUtil.getConsommation(lastNoneCons));
			PatientBill nonePAtientBill = noneCons.getPatientBill();
			System.out.println("Before Update Patient Bill: "+nonePAtientBill.getAmount());
			BigDecimal psbAmount=psb.getQuantity().multiply(psb.getService().getMaximaToPay());
			nonePAtientBill.setAmount(nonePAtientBill.getAmount().add(psbAmount));
			System.out.println("After Update Patient Bill: "+nonePAtientBill.getAmount());
			PatientBillUtil.savePatientBill(nonePAtientBill);
			System.out.println("After save Patient Bill: "+nonePAtientBill.getAmount()+" With ID: "+ nonePAtientBill.getPatientBillId());
			noneCons.setPatientBill(nonePAtientBill);
			noneCons.addBillItem(psb);
			ConsommationUtil.saveConsommation(noneCons);
			System.out.println("After save Consommation: "+noneCons.getPatientBill().getAmount()+" With ID: "+ noneCons.getPatientBill().getPatientBillId());
			GlobalBill globalBillNone=noneCons.getGlobalBill();
			globalBillNone.setGlobalAmount(globalBillNone.getGlobalAmount().add(psbAmount));
			globalBillNone=GlobalBillUtil.saveGlobalBill(globalBillNone);




			//PatientServiceBill psbOld  = ConsommationUtil.getPatientServiceBill(patientServiceBillId);
			//Consommation oldCons=ConsommationUtil.getConsommation(psbOld.getConsommation().getConsommationId());
			PatientBill oldPAtientBill = oldCons.getPatientBill();
			InsuranceBill oldInsuranceBill=oldCons.getInsuranceBill();


			ThirdParty thirdParty =oldCons.getBeneficiary().getInsurancePolicy().getThirdParty();
			InsuranceRate validRate=oldCons.getBeneficiary().getInsurancePolicy().getInsurance().getRateOnDate(new Date());
			Float rateToPay=null;		//rate based on which the amount is calculated
			Float insRateToPay=null;
			if(thirdParty == null)
				rateToPay = 100-validRate.getRate();
			else
				rateToPay = (100-validRate.getRate())-thirdParty.getRate();

			BigDecimal amountToReduceOnPatientBill=psbOld.getQuantity().multiply(psbOld.getService().getMaximaToPay()).multiply(BigDecimal.valueOf(rateToPay/100));

			oldPAtientBill.setAmount(oldPAtientBill.getAmount().subtract(amountToReduceOnPatientBill));
			oldCons.setPatientBill(oldPAtientBill);
			insRateToPay=100-rateToPay;
			BigDecimal amountToReduceOnInsuranceBill=psbOld.getQuantity().multiply(psbOld.getService().getMaximaToPay().multiply(BigDecimal.valueOf(insRateToPay/100)));
			oldInsuranceBill.setAmount(oldInsuranceBill.getAmount().subtract(amountToReduceOnInsuranceBill));

			oldCons.setPatientBill(oldPAtientBill);
			oldCons.setInsuranceBill(oldInsuranceBill);
			InsuranceBillUtil.saveInsuranceBill(oldInsuranceBill);
			PatientBillUtil.savePatientBill(oldPAtientBill);
			ConsommationUtil.saveConsommation(oldCons);

			GlobalBill globalBillOld=oldCons.getGlobalBill();
			globalBillOld.setGlobalAmount(globalBillOld.getGlobalAmount().subtract(amountToReduceOnPatientBill));
			globalBillOld.setGlobalAmount(globalBillOld.getGlobalAmount().subtract(amountToReduceOnInsuranceBill));
			globalBillOld=GlobalBillUtil.saveGlobalBill(globalBillOld);


			System.out.println("Consommantion Old after Save: "+oldCons.getConsommationId());
			System.out.println("Patient Bill Old after Save: "+oldPAtientBill.getPatientBillId()+" "+oldPAtientBill.getAmount());
			System.out.println("Patient Bill Old after Save: "+oldInsuranceBill.getInsuranceBillId()+" "+oldInsuranceBill.getAmount());


		}
		if(lastNoneCons > 0){
			request.getSession().setAttribute(
					WebConstants.OPENMRS_MSG_ATTR,
					"Transfer of item(s) has been saved successfully !");
		}else {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Transfer of item(s) has been failed! Check if you selected at least one item. ");
		}

		BillPayment payment = null;
		return payment;
	}
	//===================================================

}
