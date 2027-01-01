/**
 * 
 */
package org.openmrs.module.mohbilling.service;

import org.openmrs.Concept;
import org.openmrs.Patient;
import org.openmrs.User;
import org.openmrs.api.db.DAOException;
import org.openmrs.module.mohbilling.model.*;
import org.openmrs.module.mohbilling.irembo.util.IremboInvoiceResult;
import org.openmrs.module.mohbilling.irembo.util.IremboPayInitiationResult;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author EMR@RBC
 * 
 */
public interface BillingService {

	/**
	 * Gets the Patient Bill from the DB by specifying the Object/ID
	 * 
	 * @param bill
	 *            , the bill to be matched
	 * @return patientBill, the bill that was matched by the entered object.
	 *         Otherwise it returns Null Object
	 * 
	 * @throws DAOException
	 */
	public PatientBill getPatientBill(Integer billId) throws DAOException;

	/**
	 * Gets all existing PatientBills
	 * 
	 * @return <code>List<PatientBill></code> a list of PatientBill
	 * 
	 * @throws DAOException
	 */
	public List<PatientBill> getAllPatientBills() throws DAOException;
	
	/**
	 * Gets all existing Bill Payments
	 * 
	 * @return <code>List<BillPayment></code> a list of BillPayment
	 * 
	 * @throws DAOException
	 */
	public List<BillPayment> getAllBillPayments() throws DAOException;

	/**
	 * Gets the insurance from the DB by specifying the Object/ID
	 * 
	 * @param insurance
	 *            , the insurance to be matched
	 * @return insurance, the insurance that was matched by the entered object.
	 *         Otherwise it returns Null Object
	 * 
	 * @throws DAOException
	 */
	public Insurance getInsurance(Integer insuranceId) throws DAOException;

	/**
	 * Gets all existing Insurances
	 * 
	 * @return <code>List<Insurance></code> a list of Insurance
	 * 
	 * @throws DAOException
	 */
	public List<Insurance> getAllInsurances() throws DAOException;

	/**
	 * Gets Insurance Policy from the DB by specifying the Object/ID
	 * 
	 * @param card
	 *            , the insurance policy to be matched
	 * @return card, the card that was matched by the entered object. Otherwise
	 *         it returns Null Object
	 * 
	 * @throws DAOException
	 */
	public InsurancePolicy getInsurancePolicy(Integer insurancePolicyId)
			throws DAOException;

	/**
	 * Gets all existing InsurancePolicies
	 * 
	 * @return <code>List<InsurancePolicy></code> a list of InsurancePolicy
	 * 
	 * @throws DAOException
	 */
	public List<InsurancePolicy> getAllInsurancePolicies() throws DAOException;

	/**
	 * Saves the Patient Bill to the DB by passing the Object to be saved
	 * 
	 * @param bill
	 *            , the bill to be saved
	 * 
	 * @throws DAOException
	 */
	PatientBill savePatientBill(PatientBill bill) throws DAOException;

	List<PatientBill> getPatientBillsByPagination(Integer startIndex, Integer pageSize,
		String orderBy, String orderDirection) throws DAOException;


	/**
	 * Saves the Insurance to the DB by passing the Object to be saved
	 * 
	 * @param insurance
	 *            , the insurance to be saved
	 * 
	 * @throws DAOException
	 */
	public void saveInsurance(Insurance insurance) throws DAOException;

	/**
	 * Saves the Insurance Policy to the DB by passing the Object to be saved
	 * 
	 * @param card
	 *            , the card to be saved
	 * 
	 * @param card
	 * @throws DAOException
	 */
	public void saveInsurancePolicy(InsurancePolicy card) throws DAOException;

	/**
	 * Gets a Facility Service Price to the DB
	 * 
	 * @param id
	 *            , The Facility Service Price ID to be matched
	 * @return the matched Facility Service Price
	 * 
	 * @throws DAOException
	 */
	public FacilityServicePrice getFacilityServicePrice(Integer id)
			throws DAOException;

	/**
	 * Gets all existing Service Categories from the DB
	 * 
	 * @return list of Service Categories
	 * @throws DAOException
	 */
	public List<ServiceCategory> getAllServiceCategories() throws DAOException;

	/**
	 * Gets all existing Facility Service Prices from the DB
	 * 
	 * @return list of Facility Service Prices
	 * @throws DAOException
	 */
	public List<FacilityServicePrice> getAllFacilityServicePrices()
			throws DAOException;

	/**
	 * Adds a Facility Service Price to the DB
	 * 
	 * @param fsp
	 *            , the facility service price to save
	 * 
	 * @throws DAOException
	 */
	public void saveFacilityServicePrice(FacilityServicePrice fsp)
			throws DAOException;

	public List<BillableService> getAllBillableServices();

	public Float getPaidAmountPerInsuranceAndPeriod(Insurance insurance,
													Date startDate, Date endDate);


	/**
	 * Gets the InsurancePolicyCard by unique InsuranceCardNo
	 * 
	 * @param insuranceCardNo
	 *            the unique insurance card number
	 * @return insurancePolicyCard that matches the unique card number
	 */
	public InsurancePolicy getInsurancePolicyByCardNo(String insuranceCardNo);

	/**
	 * Gets all patient bills by entered parameters
	 * 
	 * @param insurance
	 * @param startDate
	 * @param endDate
	 * @param patientId
	 * @param serviceName
	 * @return
	 */
	public List<PatientBill> billCohortBuilder(Insurance insurance, Date startDate,
											   Date endDate, Integer patientId, String serviceName,
											   String billStatus, String billCollector);
	
	public List<BillPayment> paymentsCohortBuilder(Insurance insurance, Date startDate,
												   Date endDate, Integer patientId, String serviceName,
												   String billStatus, String billCollector);

	/**
	 * Gets a BillableService by selecting those having the provided
	 * FacilityServicePrice and the Insurance.
	 * 
	 * @param price
	 *            the FacilityServicePrice
	 * @param insurance
	 *            the Insurance
	 * @return BillableService that matches both FacilityServicePrice and
	 *         Insurance
	 */
	public BillableService getBillableServiceByConcept(
			FacilityServicePrice price, Insurance insurance);

	/**
	 * Gets a Third Party from the DB
	 * 
	 * @param id
	 *            , The Third Party ID to be matched
	 * @return the matched Third Party
	 * 
	 * @throws DAOException
	 */
	public ThirdParty getThirdParty(Integer thirdPartyId) throws DAOException;

	/**
	 * Gets all Third Parties
	 * 
	 * @return
	 */
	public List<ThirdParty> getAllThirdParties() throws DAOException;

	/**
	 * Adds a Third Party to the DB
	 * 
	 * @param thirdParty
	 *            , the Third Party to save
	 * 
	 * @throws DAOException
	 */
	public void saveThirdParty(ThirdParty thirdParty) throws DAOException;

	/**
	 * Gets a Beneficiary by passing its PolicyNumber
	 * 
	 * @param policyIdNumber
	 *            the Number of the policy card to be matched
	 * @return beneficiary that matches
	 * @throws DAOException
	 */
	public Beneficiary getBeneficiaryByPolicyNumber(String policyIdNumber)
			throws DAOException;

	/**
	 * Gets the InsurancePolicy for a given Beneficiary
	 * 
	 * @param beneficiary
	 *            the one to be
	 * @return InsurancePolicy that matches
	 */
	public InsurancePolicy getInsurancePolicyByBeneficiary(
			Beneficiary beneficiary);

	/**
	 * Gets a Billable Service by matching a given Id
	 * 
	 * @param id
	 *            the Id for Billable Service
	 * @return BillableService that matches
	 */
	public BillableService getBillableService(Integer id);

	/**
	 * Gets a Service Category by its ID
	 * 
	 * @param id
	 *            of a service to be matched
	 * @return serviceCategory that matches
	 */
	public ServiceCategory getServiceCategory(Integer id);

	/**
	 * Gets all BillableServices that matches the provided Service Category
	 * @param insurance 
	 * 
	 * @param sc
	 *            the Service Category to match
	 * @return billableServices a list of all Billable Services that are in a
	 *         category
	 */
	public List<BillableService> getBillableServiceByCategory(ServiceCategory sc);

	/**
	 * Gets a Facility Service Price by providing a Concept
	 * 
	 * @param concept
	 *            the concept to be matched
	 * @return facilityServicePrice that matches the concept
	 */
	public FacilityServicePrice getFacilityServiceByConcept(Concept concept);

	/**
	 * Gets all Billable Services for a given Facility Service Price
	 * 
	 * @param fsp
	 *            the FacilityServicePrice to match
	 * @return billableServices that matches the fsp
	 */
	public List<BillableService> getBillableServicesByFacilityService(
			FacilityServicePrice fsp);

	/**
	 * Gets all Billable Services that correspond to a given Insurance
	 * 
	 * @param insurance
	 *            the Company to be matched
	 * @return billableServices that matches the Insurance
	 */
	public List<BillableService> getBillableServicesByInsurance(
			Insurance insurance);

	/**
	 * Gets all PolicyIds that are associated to the given patient
	 * 
	 * @param patientId
	 *            the patient ID to match
	 * @return list of String[] : {INSURANCE NAME, POLICY ID}
	 */
	public List<String[]> getPolicyIdByPatient(Integer patientId);
	
	/**
	 * 
	 * @param Gets billPayments by date and collector
	 * @param collector
	 * @return
	 */
	public List<BillPayment> getBillPaymentsByDateAndCollector(Date createdDate, Date endDate, User collector);
	
	/**
	 * 
	 * @param Gets service category by name
	 * @param name
	 * @return
	 */
	public ServiceCategory getServiceCategoryByName(String name, Insurance insurance);
	
	/**
	 * gets a list of payments' dates
	 * @param insurance
	 * @param startDate
	 * @param endDate
	 * @param patientId
	 * @param serviceName
	 * @param billStatus
	 * @param billCollector
	 * @return List<Date>
	 */
	public List<Date> getRevenueDatesBetweenDates(Date startDate, Date endDate);;
	
	public Map<String,Double> getRevenueByService(Date receivedDate, String[] serviceCategory, String collector, Insurance insurance);
	
	public  Object[]  getBills(Date startDate, Date endDate, User collector);
	
	public List<PatientBill> getPatientBillsByCollector(Date receivedDate, User collector);
	
	public PatientBill getBills(Patient patient, Date startDate, Date endDate);
	
	public InsuranceRate getInsuranceRateByInsurance(Insurance insurance);
	
	public List<Beneficiary> getBeneficiaryByCardNumber(String cardNo);
	
	public List<InsurancePolicy> getInsurancePoliciesBetweenTwodates(Date startDate, Date endDate);
	
	public List<PatientBill> getBillsByBeneficiary(Beneficiary beneficiary, Date startDate, Date endDate);
	
	public void loadBillables(Insurance insurance);
	
	public List<Object[]> getBaseBillableServices(Insurance i);

	public List<Object[]> getPharmacyBaseBillableServices(Insurance i);
	
	
	/**
	 * gets refunded bills 
	 * 
	 * @param startDate
	 * @param endDate
	 * @param collector
	 * @return
	 */
	public Set<PatientBill> getRefundedBills(Date startDate, Date endDate, User collector);

	/**
	 * saves the departement Object to the DB
	 * @param departement to be saved	
	 * @return Departement 
	 */
	public Department saveDepartement(Department departement);
	
	/**
	 * Get encounter by idententifier departementid
	 * @param departementId
	 * @return departement with given identifier departementId
	 */
	public Department getDepartement(Integer departementId);
	
	/**
	 * Get all departements in the Hospital
	 * @return List<Department> departements including the voided ones
	 */
	public List<Department> getAllDepartements();
	
	/**
	 * Saves the the hop services to the DB
	 * @param service  the  hopital services to be saved
	 * @return hopService
	 */
	public HopService saveHopService(HopService service);
	
	/**
	 * Gets all Hospital services(LABO,Pharmacy) that can be served by any Departement
	 * If Departement is null,it returns  all service
	 * @return List<HopServices> services
	 */
	public List<HopService>getAllHopService();
	

	/**
	 * Get Hop Service by id
	 * @param serviceId
	 * @return Hop Service
	 */
	public HopService getHopService(Integer serviceId);

	public HopService getHopService(String name);

	/**
	 * saves Admission to the DB
	 * @param admission the admission to be saved
	 * @return admission
	 */
	public Admission saveAdmission(Admission admission);
    
	/**
	 * Get patient admission
	 * @param admissionid matching with admission
	 * @return admission
	 */
	public Admission getPatientAdmission(Integer admissionid);
	
	/**
	 * Get GlobalBill
	 * @param globalBill 
	 * @return GlobalBill
	 */
	public GlobalBill saveGlobalBill(GlobalBill globalBill);

	/**
	 * Recovery-locks a global bill and saves it. Billing owns the recovery-lock
	 * columns on the global bill table; callers must not write those columns themselves.
	 *
	 * @param globalBillId bill to lock
	 * @param reason why the bill is being locked
	 * @return the saved global bill
	 */
	public GlobalBill lockGlobalBillForRecovery(Integer globalBillId, String reason);
	
	/**
	 * @param globalBillId
	 * @return
	 */
	public GlobalBill GetGlobalBill(Integer globalBillId);
	
	/**
	 * Get GlobalBill by patient admission
	 * @param admission
	 * @return GlobalBill
	 */
	public GlobalBill getGlobalBillByAdmission(Admission admission);
	
	/**
	 * Get admissions list by insurance
	 * @param ip
	 * @return List<Admission>
	 */
	public List<Admission> getAdmissionsListByInsurancePolicy(InsurancePolicy ip);

	/**
	 * Admissions whose admissionDate is between start and end (inclusive),
	 * optionally filtered by a specific insurance or by a Recovery insurance group
	 * (e.g. MUTUELLE / RSSB). When {@code insuranceGroupId} is set it takes
	 * precedence over {@code insurance}.
	 */
	public List<Admission> getAdmissionsByAdmissionDate(Date startDate, Date endDate, Insurance insurance,
			Integer insuranceGroupId);

	/**
	 * Non-voided admissions whose linked global bill has {@code closing_date >= closingDateFrom}.
	 */
	public List<Admission> getAdmissionsByGlobalBillClosingDate(Date closingDateFrom);

	/**
	 * Non-voided admissions with a non-voided bill line created on/after {@code createdDateFrom}.
	 */
	public List<Admission> getAdmissionsByPatientServiceBillCreatedDate(Date createdDateFrom);

	/**
	 * Save consommation to the DB
	 * @param consommation consommat to be saved
	 */
	public void saveConsommation(Consommation consommation);

	/**
	 * save InsuranceBill to the DB
	 * @param ib
	 */
	public void saveInsuranceBill(InsuranceBill ib);

	/**
	 * Save the ThirdPartyBill to the DB
	 * @param thirdBill to be saved
	 */
	public void saveThirdPartyBill(ThirdPartyBill thirdBill);

	/**
	 * Get consommation by id
	 * @param consommationId
	 * @return consommation that  matches with consommationId
	 */
	public Consommation getConsommation(Integer consommationId);

	public CashPayment saveCashPayment(CashPayment cashPayment);

	public PatientServiceBill saveBilledItem(PatientServiceBill psb);

	public PatientServiceBill getPatientServiceBill(Integer patientServiceBillId);

	public void saveBillPayment(BillPayment bp);

	public void savePaidServiceBill(PaidServiceBill paidSb);

	/**
	 * Gets all consommation  by globalBill
	 * @param globalBill
	 * @return List<Consommation>
	 */
	public List<Consommation> getAllConsommationByGlobalBill(GlobalBill globalBill);

	/**
	 * Gets Global bill  matching with a given bill identifier
	 * @param billIdentifier
	 * @return GlobalBill
	 */
	public GlobalBill getGlobalBillByBillIdentifier(String billIdentifier);
	/**
	 * Gets List of consommations matching with a given beneficiary
	 * @param beneficiary
	 * @return List<Consommation>
	 */
	public List<Consommation> getConsommationsByBeneficiary(Beneficiary beneficiary);
	/**
	 * Gets Patient Account with a given accountId
	 * @param accountId
	 * @return PatientAccount
	 */
	public PatientAccount getPatientAccount(Integer accountId);
	/**
	 * Get patient account by patient
	 * @param account
	 * @return
	 */
	public PatientAccount getPatientAccount(Patient patient);
	/**
	 * saves patient account for cash deposit purpose
	 * @param account
	 */
	public void savePatientAccount(PatientAccount account);

	/**
	 * Gets BillPayment by a given PaymentId
	 * @param paymentId
	 * @return Billpayment
	 */
	public BillPayment getBillPayment(Integer paymentId);

	/**
	 * Gets all paid bill services by BillPayment
	 * @param payment
	 * @return List<PaidServiceBill>  paidItems
	 */
	public List<PaidServiceBill> getPaidServices(BillPayment payment);

	/**
	 * Gets consommation by patientBill
	 * @param patientBill
	 * @return consommation
	 */
	public Consommation getConsommationByPatientBill(PatientBill patientBill);
	/**
	 * saves PaymentRefund
	 * @param refund
	 * @return PaymentRefund
	 */
	public PaymentRefund savePaymentRefund(PaymentRefund refund);

	/**
	 * gets paidSericeBill matching with agiven a paidServiceBillid
	 * @param paidSviceBillid
	 * @return paidItem
	 */
	public PaidServiceBill getPaidServiceBill(Integer paidSviceBillid);

	public Set<Transaction> getTransactions(PatientAccount acc, Date startDate, Date endDate, String reason);
	

	public DepositPayment saveDepositPayment(DepositPayment depositPayment);
	/**
	 * Gets hospital services by department
	 * @param department
	 * @return List<HopService>
	 */
	public List<HopService> getHospitalServicesByDepartment(Department department);
	/**
	 * gets Transaction with a given id
	 * @param id
	 * @return Transaction
	 */
	public Transaction getTransactionById(Integer id);
	/**
	 * gets hopservice by name
	 * @param name
	 * @return HopService
	 */
	public HopService getServiceByName(String name);

	public List<PaidServiceBill> getPaidItemsByBillPayments(
			List<BillPayment> payments);
	public List<PatientServiceBill> getBillItemsByCategory(Consommation consommation, HopService service);
	public List<PatientServiceBill> getBillItemsByGroupedCategories(Consommation consommation, List<HopService> services);
	
	/**
	 * gets Global Bills between 2 dates
	 * @param date1
	 * @param date2
	 * @return list of Global bills
	 */
	public List<GlobalBill> getGlobalBills(Date date1, Date date2);

	public List<GlobalBill> getGlobalBills(Date date1, Date date2, Insurance insurance);

	public List<GlobalBill> getGlobalBills();

	public List<GlobalBill> getGlobalBillsWithNullInsurance();

	public List<Consommation> getConsommationByGlobalBills(
			List<GlobalBill> globalBills);
	
	/**
	 * gets all submitted payment refunds
	 * @return
	 */
	public List<PaymentRefund> getAllSubmittedPaymentRefunds();
	
	/**
	 * get refund by id
	 * @param id
	 * @return
	 */
	public PaymentRefund getRefundById(Integer id);
	
	public PaidServiceBillRefund getPaidServiceBillRefund(Integer paidSviceBillRefundid);
	
	public List<PaymentRefund> getRefundsByBillPayment(BillPayment payment);
	/**
	 * get all confirmed refunds between two dates and by a given collector
	 * @param startDate
	 * @param endDate
	 * @param collector
	 * @return list of PaymentRefund
	 */
	public List<PaymentRefund> getRefundsBetweenDatesAndByCollector(Date startDate, Date endDate, User collector);
	
	/**
	 * get InsurancePolicy by a given third party
	 * @param t
	 * @return InsurancePolicy
	 */
	public InsurancePolicy getInsurancePolicyByThirdParty(ThirdParty t);
	
	/**
	 * get all consommations by provided parameters
	 * @param startDate
	 * @param endDate
	 * @param insurance
	 * @param tp
	 * @param billCreator
	 * @return consommation list
	 */
	public List<Consommation> getConsommations(Date startDate, Date endDate, Insurance insurance, ThirdParty tp, User billCreator, Department department, int limit, int offSet);
	public int getTotalConsommations(Date startDate, Date endDate, Insurance insurance, ThirdParty tp, User billCreator, Department department);

	public List<Consommation> getConsommationsWithPatientNotConfirmed(Date startDate, Date endDate);

	public List<Consommation> getDCPConsommations(Date startDate, Date endDate,User billCreator);
	public void updateOtherInsurances(ServiceCategory sc);

	/**
	 * Copies maxima_to_pay from a source insurance to a target insurance for
	 * matching, non-retired billable services.
	 *
	 * @param targetInsuranceId insurance that receives the prices
	 * @param sourceInsuranceId insurance whose prices are copied
	 * @return number of target billable services updated
	 */
	public int applyInsurancePrices(Integer targetInsuranceId, Integer sourceInsuranceId);
	

	/**
	 * gets transactions by type,in a period and by cashier
	 * @param startDate
	 * @param endDate
	 * @param collector
	 * @param type
	 * @return List<DepositPayment>
	 */
	public List<Transaction> getTransactions(Date startDate, Date endDate, User collector, String type);

	public GlobalBill getOpenGlobalBillByInsuranceCardNo(String insuranceCardNo);
	public List<InsurancePolicy> getAllInsurancePoliciesByPatient(Patient patient) throws DAOException;
	public FacilityServicePrice getFacilityServiceByName(String name);

	InsuranceReport getBillItemsReportByCategory(Integer insuranceId, Date startDate, Date endDate);

	/**
	 * Insurance Report extract with an optional Recovery insurance group filter.
	 * When {@code insuranceGroupId} is set it takes precedence over {@code insuranceId}.
	 */
	InsuranceReport getBillItemsReportByCategory(Integer insuranceId, Integer insuranceGroupId, Date startDate,
			Date endDate);

	int refreshInsuranceReportEtl(Date refreshFrom, String imagingServiceIds, String procedureServiceIds);

	int refreshInsuranceReportEtl(Date refreshFrom, String imagingServiceIds, String procedureServiceIds,
			Date etlStartDate);

	int refreshInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo,
			String imagingServiceIds, String procedureServiceIds);

	int refreshInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo,
			String imagingServiceIds, String procedureServiceIds, Date etlStartDate);

	/**
	 * Rematerializes one global bill into Insurance ETL and commits independently.
	 */
	int refreshInsuranceReportEtlForGlobalBill(Integer globalBillId, String imagingServiceIds,
			String procedureServiceIds, Date etlStartDate);

	/**
	 * Clears Insurance ETL rows for the incremental refresh window and commits independently.
	 */
	int clearInsuranceReportEtlFromRefreshDate(Date refreshFrom);

	/**
	 * Clears Insurance ETL rows for a global bill id window and commits independently.
	 */
	int clearInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo);

	List<Integer> listInsuranceReportSourceGlobalBillIds(Integer globalBillIdFrom, Integer globalBillIdTo,
			Date refreshFrom, Date etlStartDate);

	int deleteInsuranceReportEtlBeforeStartDate(Date etlStartDate);

	Date getLatestInsuranceReportEtlClosingDate();

	Integer getMinimumInsuranceReportSourceGlobalBillId(Date etlStartDate);

	Integer getMaximumInsuranceReportSourceGlobalBillId(Date etlStartDate);

	List<PaymentRevenue> getCashierReportFromEtl(Date startDate, Date endDate, Integer collectorId,
			String paymentType, String reportType, List<HopService> reportColumns);

	BigDecimal getCashierReportTotalPaidFromEtl(Date startDate, Date endDate, Integer collectorId,
			String paymentType);

	int refreshCashierReportEtl(Date refreshFrom);

	int refreshCashierReportEtlByPaymentIdRange(Integer paymentIdFrom, Integer paymentIdTo);

	Date getLatestCashierReportEtlPaymentDate();

	Integer getMaximumCashierReportEtlPaymentId();

	Integer getMinimumCashierReportSourcePaymentId();

	Integer getMaximumCashierReportSourcePaymentId();

	List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId);

	List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId, String excludedInsuranceName, Integer firstResult, Integer maxResults);

	int countBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId, Integer insuranceGroupId,
			String excludedInsuranceName);

	/**
	 * One Bill Report ETL row for a global bill (header/patient/provider/diagnosis fields).
	 */
	BillReportItem getBillReportHeaderFromEtl(Integer globalBillId);

	/**
	 * Global bills present in Bill Report ETL or Insurance Report ETL but not both,
	 * for the given item-created month range (all insurers).
	 */
	List<BillInsuranceReconciliationItem> getBillInsuranceReconciliation(Date startDate, Date endDate);

	/**
	 * Count of distinct vouchers in Bill Report ETL for reconciliation paging.
	 */
	int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId);

	/**
	 * Same count, limited to {@code allowedInsuranceIds}. Null means no extra limit.
	 */
	int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId, Collection<Integer> allowedInsuranceIds);

	/**
	 * Paginated voucher-level Bill vs Insurance Report comparison for reconciliation.
	 */
	List<ReconciliationBillSummaryItem> getReconciliationBillSummaries(Date startDate, Date endDate,
			Integer insuranceId, Integer insuranceGroupId, Integer firstResult, Integer maxResults);

	/**
	 * Same page, limited to {@code allowedInsuranceIds}. Null means no extra limit.
	 */
	List<ReconciliationBillSummaryItem> getReconciliationBillSummaries(Date startDate, Date endDate,
			Integer insuranceId, Integer insuranceGroupId, Integer firstResult, Integer maxResults,
			Collection<Integer> allowedInsuranceIds);

	/**
	 * Distinct global bills in the Insurance Report extract (paging total).
	 */
	int countInsuranceReportGlobalBills(Integer insuranceId, Integer insuranceGroupId, Date startDate, Date endDate);

	/**
	 * Same count, limited to {@code allowedInsuranceIds}. Null means no extra limit.
	 */
	int countInsuranceReportGlobalBills(Integer insuranceId, Integer insuranceGroupId, Date startDate, Date endDate,
			Collection<Integer> allowedInsuranceIds);

	/**
	 * One page of the Insurance Report extract, paged by global bill so month slices stay together.
	 */
	InsuranceReport getInsuranceReportPageFromEtl(Integer insuranceId, Integer insuranceGroupId, Date startDate,
			Date endDate, int firstGlobalBill, int maxGlobalBills);

	/**
	 * Same page, limited to {@code allowedInsuranceIds}. Null means no extra limit.
	 */
	InsuranceReport getInsuranceReportPageFromEtl(Integer insuranceId, Integer insuranceGroupId, Date startDate,
			Date endDate, int firstGlobalBill, int maxGlobalBills, Collection<Integer> allowedInsuranceIds);

	/**
	 * Subset of the given global bills that Recovery has locked.
	 */
	Set<Integer> getRecoveryLockedGlobalBillIds(Collection<Integer> globalBillIds);

	/**
	 * Bill 100% and Insurance Report 100% totals per insurer for an item-created month window.
	 */
	List<DashboardInsuranceTotal> getDashboardInsuranceTotals(Date startDate, Date endDate);

	/**
	 * Newest Irembo HTTP calls in the window. Bodies are omitted.
	 */
	List<IremboHttpLog> listIremboHttpLogs(Date from, Date to, int limit);

	/**
	 * Newest Irembo HTTP calls in the window. When {@code failedOnly} is true, only calls with no
	 * response or a status outside 200 to 299 are returned.
	 */
	List<IremboHttpLog> listIremboHttpLogs(Date from, Date to, int limit, boolean failedOnly);

	/**
	 * Newest calls in the window with one status. A null {@code httpStatus} selects calls with no response.
	 */
	List<IremboHttpLog> listIremboHttpLogsByStatus(Date from, Date to, Integer httpStatus, int limit);

	/** Call counts grouped by HTTP status for the window. A null status is no response. */
	List<IremboHttpStatusCount> countIremboHttpStatuses(Date from, Date to);

	/**
	 * One Irembo HTTP call, including request and response bodies.
	 */
	IremboHttpLog getIremboHttpLog(Long id);

	/**
	 * Per-minute request counts and average durations, including minutes with no calls.
	 */
	List<IremboHttpMinute> getIremboHttpMinutes(Date from, Date to);

	/**
	 * Calls per day and HTTP status over every logged row, oldest day first. Days with no calls are not returned.
	 */
	List<IremboHttpStatusDay> getIremboHttpStatusDays();

	/**
	 * Admission, Bill Report voucher, and Insurance Report voucher counts for one admission date.
	 * {@code dayStart} is inclusive and {@code dayEnd} is exclusive.
	 */
	BuildReportDayCounts getBuildReportDayCounts(Date dayStart, Date dayEnd);

	/**
	 * Non-voided admissions whose admission date falls in {@code [dayStart, dayEnd)}.
	 */
	List<BuildReportAdmission> listBuildReportAdmissions(Date dayStart, Date dayEnd);

	/**
	 * Bill Report ETL lines and Insurance Report ETL rows for one admission.
	 */
	BuildReportAdmissionDetail getBuildReportAdmissionDetail(Integer admissionId);

	/**
	 * Global bill id for an admission, or null when the admission has no global bill.
	 */
	Integer getBuildReportGlobalBillId(Integer admissionId);

	/**
	 * Deletes up to {@code batchSize} log rows older than {@code cutoff}.
	 */
	int purgeIremboHttpLogsBefore(Date cutoff, int batchSize);

	/** Bill vs Insurance summary of one voucher over every month, or null when it has no Bill ETL rows. */
	ReconciliationBillSummaryItem getReconciliationBillSummaryForGlobalBill(Integer globalBillId);

	/**
	 * Same voucher summary, with Bill and Insurance amounts limited to the item-created month window.
	 */
	ReconciliationBillSummaryItem getReconciliationBillSummaryForGlobalBill(Integer globalBillId, Date startDate,
			Date endDate);

	/** Every Insurance ETL month slice of one voucher. */
	InsuranceReport getInsuranceReportForGlobalBillFromEtl(Integer globalBillId);

	/**
	 * Insurance Report rows of one voucher whose {@code report_period_month} is inside the selected window.
	 */
	InsuranceReport getInsuranceReportForGlobalBillFromEtl(Integer globalBillId, Date startDate, Date endDate);

	/**
	 * Recovery insurance groups ordered by sort weight then name, with their active insurer ids.
	 */
	List<InsuranceReportGroup> getInsuranceReportGroups(boolean includeRetired);

	InsuranceReportGroup getInsuranceReportGroup(Integer groupId);

	/** Active group with this name, ignoring case, or null. */
	InsuranceReportGroup getInsuranceReportGroupByName(String name);

	/**
	 * Creates a group when {@code groupId} is null, otherwise renames it and changes its sort weight.
	 * Requires {@link org.openmrs.module.mohbilling.businesslogic.BillingConstants#PRIVILEGE_MANAGE_INSURANCE_GROUPS}.
	 */
	InsuranceReportGroup saveInsuranceReportGroup(Integer groupId, String name, Integer sortWeight);

	void retireInsuranceReportGroup(Integer groupId, String reason);

	/** Makes these insurers the group's members, moving each one out of any other group. */
	void setInsuranceReportGroupMembers(Integer groupId, Collection<Integer> insuranceIds);

	/**
	 * Oldest log rows, with bodies, that Irembo Checker has not accepted yet and that have failed fewer
	 * than {@code maxAttempts} sends.
	 */
	List<IremboHttpLog> getUnforwardedIremboHttpLogs(int limit, int maxAttempts);

	/**
	 * Adds one failed send to each row still waiting for Irembo Checker.
	 */
	int recordIremboHttpLogForwardFailure(Collection<Long> ids);

	/**
	 * How many of these rows are still unsent and have used all {@code maxAttempts} sends.
	 */
	int countIremboHttpLogsOutOfAttempts(Collection<Long> ids, int maxAttempts);

	/**
	 * Records that Irembo Checker accepted these log rows.
	 */
	int markIremboHttpLogsForwarded(Collection<Long> ids, Date forwardedAt);

	/**
	 * Bill Report ETL totals (100%, co-payment, RSSB) and Insurance Report totals per global bill
	 * for the item-created month window.
	 */
	List<ReconciliationBillSummaryItem> getBillReportTotalsByGlobalBillIds(List<Integer> globalBillIds,
			Date startDate, Date endDate);

	/**
	 * Facts explaining Bill vs Insurance ETL total differences for the given global bills.
	 */
	List<ReconciliationMismatchDiagnostic> getReconciliationMismatchDiagnostics(List<Integer> globalBillIds,
			Date startDate, Date endDate, Date etlStartDate);

	int refreshBillReportEtl(Date refreshFrom);

	int refreshBillReportEtlByAdmissionIdRange(Integer admissionIdFrom, Integer admissionIdTo,
			Date admissionDateFrom);

	/**
	 * Rebuilds ETL rows for a single admission. The line list is built before ETL rows are
	 * deleted, and each step commits on its own so the delete lock stays short.
	 */
	int refreshBillReportEtlForAdmission(Integer admissionId);

	java.util.List<org.openmrs.module.mohbilling.model.BillReportItem> loadBillReportItemsForAdmission(
			Integer admissionId);

	int replaceBillReportEtlForAdmission(Integer admissionId,
			java.util.List<org.openmrs.module.mohbilling.model.BillReportItem> items);

	void enqueueReportEtlDirty(Integer admissionId, Integer globalBillId, int debounceSeconds);

	org.openmrs.module.mohbilling.model.ReportEtlDirtyMark claimNextReportEtlDirty(int leaseSeconds);

	boolean completeReportEtlDirty(org.openmrs.module.mohbilling.model.ReportEtlDirtyMark mark);

	void postponeReportEtlDirty(org.openmrs.module.mohbilling.model.ReportEtlDirtyMark mark, int backoffSeconds,
			String error);

	/**
	 * Deletes ETL rows for admissions on/after {@code refreshFrom} in its own transaction.
	 */
	int clearBillReportEtlFromAdmissionDate(Date refreshFrom);

	int deleteBillReportEtlBeforeAdmissionDate(Date startDate);

	/**
	 * Purges Bill Report ETL rows outside the configured insurance allow/deny filter.
	 */
	int deleteBillReportEtlOutsideInsuranceFilter(java.util.Collection<Integer> allowedInsuranceIds,
			java.util.Collection<Integer> excludedInsuranceIds);

	Date getLatestBillReportEtlAdmissionDate();

	Integer getMaximumBillReportEtlAdmissionId();

	Integer getMinimumBillReportSourceAdmissionId(Date admissionDateFrom);

	Integer getMaximumBillReportSourceAdmissionId(Date admissionDateFrom);

	List<Admission> getAdmissionsByAdmissionIdRange(Integer admissionIdFrom, Integer admissionIdTo,
			Date admissionDateFrom);

	public String getDiagnosisFromAdmissionToDischarge(String primaryAndSecondaryDiagnosis, Date startDate, Date endDate, Integer patientid);
	public List<PatientBillIrembo> getUnpaidBills(Patient patient) throws DAOException;
	public List<PatientBill> getUnpaidBillsWithInvoiceNumber() throws DAOException;

	/**
	 * Unpaid (or unconfirmed) non-voided patient bills with zero due amount
	 * created on or before {@code createdOnOrBefore}.
	 */
	public List<PatientBill> getUnpaidZeroDueBillsCreatedOnOrBefore(java.util.Date createdOnOrBefore)
			throws DAOException;

	/**
	 * Unpaid (or unconfirmed) non-voided patient bills with zero due amount
	 * created within the optional inclusive date bounds.
	 */
	public List<PatientBill> getUnpaidZeroDueBillsCreatedBetween(java.util.Date createdOnOrAfter,
			java.util.Date createdOnOrBefore) throws DAOException;

	public void initIremboPay(Patient patient, PatientBill patientBill, String phoneNumber) throws DAOException;

	IremboPayInitiationResult initIremboPayWithResult(Patient patient, PatientBill patientBill, String phoneNumber)
			throws DAOException;

	public PatientBill getInvoiceStatus(String invoiceId) throws DAOException;

	/**
	 * Process Irembo Pay callback in a single transaction: validate, update PatientBill,
	 * create BillPayment, update PatientServiceBills and create PaidServiceBills.
	 * Rolls back on any exception.
	 */
	void processIrembopayCallback(String invoiceNumber, Boolean success, java.math.BigDecimal callbackAmount,
		String paymentReference, String paidAtStr, String paymentStatus);
	void processIrembopayBatchCallback(String batchNumber, java.util.List<String> childInvoices, Boolean success,
		String paymentReference, String paidAtStr, String paymentStatus);

	public PatientBill getPatientBillByInvoiceNumber(String invoiceId) throws DAOException;

	public List<PatientServiceBill> getPatientServiceBillByConsomation(Integer consommationId) throws DAOException;

	public PatientBill getPatientBillStatus(String invoiceId) throws DAOException;

	public List<Consommation> getConsommationsOld(Date startDate, Date endDate, Insurance insurance, ThirdParty tp, User billCreator, Department department);

	public String createIremboInvoice(Patient patient, PatientBill patientBill, String phoneNumber) throws DAOException;

	IremboInvoiceResult ensureIremboInvoice(Patient patient, PatientBill patientBill, String phoneNumber) throws DAOException;

	public void initIremboPayBatch(Patient patient,List<String> invoices, String phoneNumber) throws DAOException;

	/**
	 * Batch initiation with rollback on batch creation failure (clears newly created invoice mappings).
	 * Payment initiation failure notifies the caller but keeps batch_number mapped for retry.
	 */
	IremboPayInitiationResult initIremboPayBatchWithResult(Patient patient, List<String> invoices, String phoneNumber,
			List<Integer> newlyInvoicedBillIds) throws DAOException;

	IremboPayInitiationResult initIremboPayBatchForBillIds(List<Integer> billIds, String phoneNumber)
			throws DAOException;

	public RhipIntegrationLog saveRhipIntegrationLog(RhipIntegrationLog log);
	public List<RhipIntegrationLog> getRecentRhipIntegrationLogs(Integer limit);
	public List<RhipIntegrationLog> getRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria, Integer firstResult, Integer maxResults);
	public Integer countRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria);

	/**
	 * Creates an ambulance consommation bill for the given insurance policy.
	 * Kilometers are billed as quantity against the insurance billable service that matches
	 * global property {@code mohbilling.ambulance.facilityServicePriceName}
	 * (default: {@code Ambulance per 1km-RHIC-ADMN-002}).
	 * The resulting consommation is attached to the patient's open GlobalBill and uses the
	 * department from {@code mohbilling.ambulance.departmentId}.
	 *
	 * @param insurancePolicyNumber insurance card / policy number
	 * @param kilometers number of kilometers (must be &gt; 0); used as bill item quantity
	 * @param description free-text description stored on the bill item
	 * @return the saved Consommation including PatientBill / InsuranceBill / ThirdPartyBill
	 */
	Consommation createAmbulanceBill(String insurancePolicyNumber, int kilometers, String description);

	/**
	 * Soft-deletes (voids) an ambulance consommation created by {@link #createAmbulanceBill}.
	 * Refuses deletion when the bill is already paid, has payment records, or has an active
	 * Irembo invoice. Recalculates related bill amounts and the parent GlobalBill total.
	 *
	 * @param consommationId id of the ambulance consommation to void
	 * @param voidReason reason stored on voided records (defaults when blank)
	 * @return the voided consommation
	 */
	Consommation deleteAmbulanceBill(Integer consommationId, String voidReason);

	/**
	 * Updates an unpaid ambulance consommation created by {@link #createAmbulanceBill}.
	 * Can change kilometers (quantity) and/or description. Recalculates patient/insurance/
	 * third-party amounts and the parent GlobalBill total.
	 *
	 * @param consommationId id of the ambulance consommation to update
	 * @param kilometers new distance in kilometers (quantity); must be &gt; 0
	 * @param description new free-text description for the bill line
	 * @return the updated consommation
	 */
	Consommation updateAmbulanceBill(Integer consommationId, int kilometers, String description);

	public RhipVoucherItemRecord saveRhipVoucherItemRecord(RhipVoucherItemRecord record);
	public List<RhipVoucherItemRecord> getRhipVoucherItemRecordsByGlobalBill(GlobalBill globalBill);
	public RhipVoucherItemRecord getLatestRhipVoucherItemRecord(PatientServiceBill patientServiceBill);
	public RhipVoucherSubmission saveRhipVoucherSubmission(RhipVoucherSubmission submission);
	public List<RhipVoucherSubmission> getRhipVoucherSubmissionsByGlobalBill(GlobalBill globalBill);
	public RhipVoucherSubmission getLatestRhipVoucherSubmission(GlobalBill globalBill);
	public RhipVoucherSubmission getSuccessfulRhipVoucherSubmission(GlobalBill globalBill);
	public List<GlobalBill> getRhipVoucherSubmissionGlobalBills(RhipVoucherSubmissionSearchCriteria criteria,
			Integer firstResult, Integer maxResults);
	public Integer countRhipVoucherSubmissionGlobalBills(RhipVoucherSubmissionSearchCriteria criteria);

	/**
	 * @return the ids of all the global bills that match the criteria, without loading the bills
	 */
	public List<Integer> getRhipVoucherSubmissionGlobalBillIds(RhipVoucherSubmissionSearchCriteria criteria);

	public Proforma saveProforma(Proforma proforma);
	public Proforma getProforma(Integer proformaId);
	public Proforma getProformaByUuid(String uuid);
	public List<Proforma> getProformas(Patient patient, Insurance insurance, Date startDate, Date endDate,
			String status, String identifier, Integer maxResults);
}
