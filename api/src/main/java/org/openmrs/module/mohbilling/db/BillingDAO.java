/**
 * The contents of this file are subject to the OpenMRS Public License
 * Version 1.0 (the "License"); you may not use this file except in
 * compliance with the License. You may obtain a copy of the License at
 * http://license.openmrs.org
 *
 * Software distributed under the License is distributed on an "AS IS"
 * basis, WITHOUT WARRANTY OF ANY KIND, either express or implied. See the
 * License for the specific language governing rights and limitations
 * under the License.
 *
 * Copyright (C) OpenMRS, LLC.  All Rights Reserved.
 */
package org.openmrs.module.mohbilling.db;

import org.openmrs.Concept;
import org.openmrs.Patient;
import org.openmrs.User;
import org.openmrs.api.db.DAOException;
import org.openmrs.module.mohbilling.model.*;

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

/**
 * @author emr
 *
 */
public interface BillingDAO {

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
	 * Gets paginated and ordered list of patient bills
	 *
	 * @param startIndex starting index for pagination
	 * @param pageSize number of records per page
	 * @param orderBy field to order by
	 * @param orderDirection asc or desc
	 * @return List<PatientBill> paginated and ordered list of bills
	 * @throws DAOException
	 */
	public List<PatientBill> getPatientBillsByPagination(Integer startIndex, Integer pageSize, String orderBy,
		String orderDirection) throws DAOException;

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
	public void savePatientBill(PatientBill bill) throws DAOException;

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
	 * Gets all existing Service Categorie from the DB
	 * 
	 * @return list of Service Categorie Prices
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

	/**
	 * get all billable services
	 * 
	 * @return
	 */

	public List<BillableService> getAllBillableServices();

	/**
	 * get all billable services
	 * 
	 * @return
	 */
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
	public List<BillPayment> paymentsCohortBuilder(Insurance insurance, Date startDate,
												   Date endDate, Integer patientId, String serviceName,
												   String billStatus, String billCollector);
	/**
	 * Gets all bill payments by entered parameters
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
	 * Adds a Third Party from the DB
	 * 
	 * @param thirdParty
	 *            , the Third Party to save
	 * 
	 * @throws DAOException
	 */
	public void saveThirdParty(ThirdParty thirdParty) throws DAOException;

	/**
	 * get all Third Parties
	 * 
	 * @return
	 */
	public List<ThirdParty> getAllThirdParties() throws DAOException;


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
	 * 
	 * @param sc
	 *            the Service Category to match
	 * @param insurance 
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
	 * Get all BIllPayments 
	 * 
	 * 
	 * @return
	 */
	
	
	public List<BillPayment> getAllBillPayments();
	
	/**
	 * 
	 * @param Gets billPayments by date and collector
	 * @param collector
	 * @return
	 */

	public List<BillPayment> getBillPaymentsByDateAndCollector(
			Date createdDate, Date endDate, User collector);
	
	/**
	 * 
	 * @param Gets service category by name
	 * @param name
	 * @return
	 */
	public ServiceCategory getServiceCategoryByName(String name, Insurance insurance);
	
	/**
	 * 
	 * @param startDate
	 * @param endDate
	 * @return
	 */
	public List<Date> getRevenueDatesBetweenDates(Date startDate, Date endDate);
	
	public Map<String,Double> getRevenueByService(Date receivedDate, String[] serviceCategory, String collector, Insurance insurance);
	

	public Object[] getBills(Date startDate, Date endDate, User collector);

	public List<PatientBill> getPatientBillsByCollector(Date receivedDate,
														User collector);

	public PatientBill getBills(Patient patient, Date startDate, Date endDate);

	public InsuranceRate getInsuranceRateByInsurance(Insurance insurance);
	
	public List<Beneficiary> getBeneficiaryByCardNumber(String cardNo);

	public List<InsurancePolicy> getInsurancePoliciesBetweenTwodates(
			Date startDate, Date endDate);

	public List<PatientBill> getBillsByBeneficiary(Beneficiary beneficiary,
												   Date startDate, Date endDate);
	
	public void loadBillables(Insurance insurance);
	
	public List<Object[]> getBaseBillableServices(Insurance i);
	
	/**
	 * @param 
	 * @return
	 */
	public List<Object[]> getPharmacyBaseBillableServices(Insurance i);
	

	public Set<PatientBill> getRefundedBills(Date startDate, Date endDate, User collector);

	/**
	 * saves Departement object in the DB
	 * @param departement to be saved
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
	 * Gets all Hospital services(LABO,Pharmacy) that can be served by Departement
	 * If Departement is null,it returns  all service
	 * if departement is not null,it retuns list of services served by this department
	 * @return List<HopServices> services
	 */
	public List<HopService> getAllHopService();

	public HopService getHopService(Integer serviceId);
	public HopService getHopService(String name);

	/**
	 * Saves admission to DB
	 * Save admission to DB
	 * @param admission admission to be saved
	 * @return admission saved
	 */
	public Admission saveAdmission(Admission admission);

	/**
	 * @param admissionid
	 * @return
	 */
	public Admission getPatientAdmission(Integer admissionid);

	/**
	 * @param globalBill
	 * @return
	 */
	public GlobalBill saveGlobalBill(GlobalBill globalBill);

	/**
	 * Get GlobalBillBy id 
	 * @param globalBillId
	 * @return GlobalBill 
	 */
	public GlobalBill GetGlobalBill(Integer globalBillId);

	/**
	 * Get global bill by admission
	 * @param admission
	 * @return Admission
	 */
	public GlobalBill getGlobalBillByAdmission(Admission admission);

	/**
	 * Get a List of admission by insurance policy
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
	 * Non-voided admissions whose linked global bill has {@code closing_date >= closingDateFrom}
	 * (inclusive). Used so Bill Report ETL incremental refresh also picks bills closed in the
	 * window even when admission_date is older.
	 */
	public List<Admission> getAdmissionsByGlobalBillClosingDate(Date closingDateFrom);

	/**
	 * Non-voided admissions that have at least one non-voided patient service bill with
	 * {@code created_date >= createdDateFrom} (cross-month / late item refresh).
	 */
	public List<Admission> getAdmissionsByPatientServiceBillCreatedDate(Date createdDateFrom);

	public void saveConsommation(Consommation consommation);

	public void saveInsuranceBill(InsuranceBill ib);

	public void saveThirdPartyBill(ThirdPartyBill thirdBill);

	public Consommation getConsommation(Integer consommationId);

	public CashPayment saveCashPayment(CashPayment cashPayment);

	public PatientServiceBill saveBilledItem(PatientServiceBill psb);

	public PatientServiceBill getPatientServiceBill(Integer patientServiceBillId);

	public void getPatientServiceBill(BillPayment bp);

	public void savePaidServiceBill(PaidServiceBill paidSb);

	/**
	 * Gets all consommations by globalBill
	 * @param globalBillid
	 * 
	 */
	public List<Consommation> getAllConsommationByGlobalBill(GlobalBill globalBill);

	/**
	 * Gets GlobalBill matching with a given billIdentifier
	 * @param billIdentifier
	 * @return GlobalBill
	 */
	public GlobalBill getGlobalBillByBillIdentifier(String billIdentifier);
	
	public void savePatientAccount(PatientAccount account);
	/**
	 * Gets Patient Account with a given accountId
	 * @param accountId
	 * @return PatientAccount
	 */
	public PatientAccount getPatientAccount(Integer accountId);
	/**
	 * gets transactions set by given parameters among PatientAccount, startDate, endDate and/or reason
	 * @param acc
	 * @param startDate
	 * @param endDate
	 * @param reason
	 * @return transactions set
	 */
	public Set<Transaction> getTransactions(PatientAccount acc, Date startDate, Date endDate, String reason);
	
	public PatientAccount getPatientAccount(Patient patient);
	
	public DepositPayment saveDepositPayment(DepositPayment depositPayment);

	/**
	 * Gets all consommations matching with a given Beneficiary
	 * @param beneficiary
	 * @return consommations list
	 */
	public List<Consommation> getConsommationsByBeneficiary(Beneficiary beneficiary);

	/**
	 * Gets BillPayment by a given paymentId
	 * @param paymentId
	 * @return billPayment
	 */
	public BillPayment getBillPayment(Integer paymentId);
	public List<BillPayment> getBillPaymentsByPatientBill(PatientBill patientBill);

	/**
	 * Gets all paid service bills by BillPayment
	 * @param payment
	 * @return List<PaidServiceBill> paidItems
	 */
	public List<PaidServiceBill> getPaidServices(BillPayment payment);

	/**
	 * Gets Consommation  by patientBill
	 * @param patientBill
	 * @return Consommation
	 */
	public Consommation getConsommationByPatientBill(PatientBill patientBill);
      
	/**
	 * saves payment refund to the DB
	 * @param refund
	 * @return PaymentRefund
	 */
	public PaymentRefund savePaymentRefund(PaymentRefund refund);
	/**
	 *gets paidServiceBill matching with a given paidServiceBillid
	 * @param paidSviceBillid
	 * @return paidItem
	 */
	public PaidServiceBill getPaidServiceBill(Integer paidSviceBillid);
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
	 * Gets hospital service by name
	 * @param name
	 * @return HospitalService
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

	/**
	 * gets Global Bills between 2 dates
	 * @param date1
	 * @param date2
	 * @param insurance
	 * @return list of Global bills	 */

	public List<GlobalBill> getGlobalBills(Date date1, Date date2, Insurance insurance);

	/**
	 * Reads the materialized insurance report populated by the billing scheduler.
	 */
	InsuranceReport getBillItemsByCategoryFromEtl(Integer insuranceId, Date startDate, Date endDate);

	/**
	 * Same as {@link #getBillItemsByCategoryFromEtl(Integer, Date, Date)} with optional
	 * Recovery insurance group filter, matching Bill Report.
	 * When {@code insuranceGroupId} is set it takes precedence over {@code insuranceId}.
	 */
	InsuranceReport getBillItemsByCategoryFromEtl(Integer insuranceId, Integer insuranceGroupId, Date startDate,
			Date endDate);

	/**
	 * Rebuilds all ETL rows, or rows whose closing date is at or after {@code refreshFrom}.
	 */
	int refreshInsuranceReportEtl(Date refreshFrom, String imagingServiceIds, String procedureServiceIds);

	int refreshInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo,
			String imagingServiceIds, String procedureServiceIds);

	/**
	 * Deletes and rematerializes Insurance ETL rows for a single global bill (short transaction).
	 */
	int refreshInsuranceReportEtlForGlobalBill(Integer globalBillId, String imagingServiceIds,
			String procedureServiceIds, Date etlStartDate);

	/**
	 * Clears Insurance ETL rows in the incremental refresh window (admission/closing/period).
	 */
	int clearInsuranceReportEtlFromRefreshDate(Date refreshFrom);

	/**
	 * Clears Insurance ETL rows for a global bill id window (full-refresh chunk).
	 */
	int clearInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo);

	/**
	 * Source global bill ids to rematerialize (optional id range and/or refresh-from window),
	 * floored by {@code etlStartDate}.
	 */
	List<Integer> listInsuranceReportSourceGlobalBillIds(Integer globalBillIdFrom, Integer globalBillIdTo,
			Date refreshFrom, Date etlStartDate);

	int deleteInsuranceReportEtlBeforeStartDate(Date etlStartDate);

	Date getLatestInsuranceReportEtlClosingDate();

	Integer getMinimumInsuranceReportSourceGlobalBillId(Date etlStartDate);

	Integer getMaximumInsuranceReportSourceGlobalBillId(Date etlStartDate);

	/**
	 * Reads the materialized cashier report populated by the billing scheduler.
	 */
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

	/**
	 * Reads the materialized CBHI Bill Report populated by the billing scheduler.
	 */
	List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId);

	/**
	 * Paginated Bill Report ETL read. Pass {@code firstResult}/{@code maxResults} null for all rows.
	 * {@code excludedInsuranceName} excludes that insurer when non-blank (activateNoneFeature).
	 */
	List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId, String excludedInsuranceName, Integer firstResult, Integer maxResults);

	/** Total matching Bill Report ETL rows for the same filters as the paginated read. */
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
	 * Count of distinct vouchers (global bills) in Bill Report ETL for reconciliation paging.
	 */
	int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId);

	/**
	 * Same count, limited to {@code allowedInsuranceIds}. Null means no extra limit.
	 */
	int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
			Integer insuranceGroupId, Collection<Integer> allowedInsuranceIds);

	/**
	 * Paginated voucher-level Bill vs Insurance Report comparison rows for reconciliation.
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

	IremboHttpLog getIremboHttpLog(Long id);

	List<IremboHttpMinute> listIremboHttpMinutes(Date from, Date to);

	/** Calls per day and HTTP status over every logged row, oldest day first. */
	List<IremboHttpStatusDay> listIremboHttpStatusDays();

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

	List<InsuranceReportGroup> getInsuranceReportGroups(boolean includeRetired);

	InsuranceReportGroup getInsuranceReportGroup(Integer groupId);

	Integer createInsuranceReportGroup(String name, int sortWeight, Integer creatorId);

	void updateInsuranceReportGroup(Integer groupId, String name, int sortWeight, Integer changedById);

	void retireInsuranceReportGroup(Integer groupId, Integer userId, String reason);

	/** Makes {@code insuranceIds} the active members of the group, moving each one out of any other group. */
	void setInsuranceReportGroupMembers(Integer groupId, Collection<Integer> insuranceIds, Integer userId);

	List<IremboHttpLog> listUnforwardedIremboHttpLogs(int limit, int maxAttempts);

	int recordIremboHttpLogForwardFailure(Collection<Long> ids);

	int countIremboHttpLogsOutOfAttempts(Collection<Long> ids, int maxAttempts);

	int markIremboHttpLogsForwarded(Collection<Long> ids, Date forwardedAt);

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
	 * Global bill id for a non-voided admission, or null when the admission has no global bill.
	 */
	Integer getBuildReportGlobalBillId(Integer admissionId);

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
	 * Rebuilds ETL rows for one admission. Callers that need a short write lock should load items
	 * first, then {@link #replaceBillReportEtlForAdmission(Integer, java.util.List)}.
	 */
	int refreshBillReportEtlForAdmission(Integer admissionId);

	/**
	 * Builds the Bill Report lines for one admission. Does not change ETL rows.
	 */
	java.util.List<org.openmrs.module.mohbilling.model.BillReportItem> loadBillReportItemsForAdmission(
			Integer admissionId);

	/**
	 * Replaces that admission's Bill Report ETL rows with {@code items} (delete, then batch insert).
	 * An empty list deletes the admission's report rows.
	 */
	int replaceBillReportEtlForAdmission(Integer admissionId,
			java.util.List<org.openmrs.module.mohbilling.model.BillReportItem> items);

	/**
	 * Records that this admission/global bill needs a report rebuild. Null ids are stored as 0.
	 * A repeat call for the same pair pushes {@code ready_at} out by {@code debounceSeconds}.
	 */
	void enqueueReportEtlDirty(Integer admissionId, Integer globalBillId, int debounceSeconds);

	/**
	 * Locks the oldest ready dirty row and leases it so another tick will not take it.
	 * @return null when nothing is ready
	 */
	org.openmrs.module.mohbilling.model.ReportEtlDirtyMark claimNextReportEtlDirty(int leaseSeconds);

	/**
	 * Removes the mark only when {@code generation} is unchanged (no newer save arrived).
	 */
	boolean completeReportEtlDirty(org.openmrs.module.mohbilling.model.ReportEtlDirtyMark mark);

	/**
	 * Pushes the same generation out for a retry. A newer save (new generation) is left alone.
	 */
	void postponeReportEtlDirty(org.openmrs.module.mohbilling.model.ReportEtlDirtyMark mark, int backoffSeconds,
			String error);

	int deleteBillReportEtlBeforeAdmissionDate(Date startDate);

	/**
	 * Purges Bill Report ETL rows outside the configured insurance allow/deny filter.
	 * Empty allowlist means all insurers are candidates; denylist always wins.
	 */
	int deleteBillReportEtlOutsideInsuranceFilter(Collection<Integer> allowedInsuranceIds,
			Collection<Integer> excludedInsuranceIds);

	Date getLatestBillReportEtlAdmissionDate();

	Integer getMaximumBillReportEtlAdmissionId();

	Integer getMinimumBillReportSourceAdmissionId(Date admissionDateFrom);

	Integer getMaximumBillReportSourceAdmissionId(Date admissionDateFrom);

	List<Admission> getAdmissionsByAdmissionIdRange(Integer admissionIdFrom, Integer admissionIdTo,
			Date admissionDateFrom);

	public List<GlobalBill> getGlobalBills();

	public List<GlobalBill> getGlobalBillsWithNullInsurance();
	/**
	 * gets a list of consommations matching with a given global bill list
	 * @param gb
	 * @return list of Consommations
	 */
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
	List<Consommation> getConsommationsWithPatientNotConfirmed(Date startDate, Date endDate);
	public List<Consommation> getDCPConsommations(Date startDate, Date endDate, User billCreator);
	public void updateOtherInsurances(ServiceCategory sc);

	/**
	 * Copies maxima_to_pay from a source insurance to a target insurance for
	 * billable services that share the same facility service price.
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
	public String getDiagnosisFromAdmissionToDischarge(String primaryAndSecondaryDiagnosis, Date startDate, Date endDate, Integer patientid);
	public RhipIntegrationLog saveRhipIntegrationLog(RhipIntegrationLog log);
	public List<RhipIntegrationLog> getRecentRhipIntegrationLogs(Integer limit);
	public List<RhipIntegrationLog> getRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria, Integer firstResult, Integer maxResults);
	public Integer countRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria);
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

	/*public List<PatientBill> getPatientBillsByCollector(Date receivedDate,
														User collector);

	public PatientBill getBills(Patient patient, Date startDate, Date endDate);*/

	public List<PatientBillIrembo> getUnpaidBills(Patient patient);
	public List<PatientBill> getUnpaidBillsWithInvoiceNumber();

	/**
	 * Unpaid (or unconfirmed) non-voided patient bills whose due amount is zero
	 * and whose createdDate is on or before the given cutoff.
	 */
	public List<PatientBill> getUnpaidZeroDueBillsCreatedOnOrBefore(Date createdOnOrBefore);

	/**
	 * Unpaid (or unconfirmed) non-voided patient bills whose due amount is zero
	 * and whose createdDate is within the optional inclusive bounds.
	 *
	 * @param createdOnOrAfter optional lower bound (inclusive); null = no lower bound
	 * @param createdOnOrBefore optional upper bound (inclusive); null = no upper bound
	 */
	public List<PatientBill> getUnpaidZeroDueBillsCreatedBetween(Date createdOnOrAfter, Date createdOnOrBefore);

	public PatientBill getPatientBillByInvoiceNumber(String invoiceNumber);

	public List<PatientServiceBill> getPatientServiceBillByConsomation(Integer consommationId);

	public PatientBill getPatientBillStatus(String invoiceNumber);
	public PatientBill getPatientBillStatusForUpdate(String invoiceNumber);
	public List<PatientBill> getPatientBillsByBatchNumber(String batchNumber);

	public List<Consommation> getConsommationsOld(Date startDate, Date endDate, Insurance insurance, ThirdParty tp, User billCreator, Department department);


	public Proforma saveProforma(Proforma proforma);
	public Proforma getProforma(Integer proformaId);
	public Proforma getProformaByUuid(String uuid);
	public List<Proforma> getProformas(Patient patient, Insurance insurance, Date startDate, Date endDate,
			String status, String identifier, Integer maxResults);
}
