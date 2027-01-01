/**
 * The contents of this file are subject to the OpenMRS Public License
 * Version 1.0 (the "License"); you may not use this file except in
 * compliance with the License. You may obtain a copy of the License at
 * http://license.openmrs.org
 * <p>
 * Software distributed under the License is distributed on an "AS IS"
 * basis, WITHOUT WARRANTY OF ANY KIND, either express or implied. See the
 * License for the specific language governing rights and limitations
 * under the License.
 * <p>
 * Copyright (C) OpenMRS, LLC.  All Rights Reserved.
 */
package org.openmrs.module.mohbilling.db.hibernate;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.hibernate.*;
import org.hibernate.criterion.Expression;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Projections;
import org.hibernate.criterion.Restrictions;
import org.hibernate.jdbc.Work;
import org.hibernate.transform.Transformers;
import org.hibernate.type.StandardBasicTypes;
import org.openmrs.Concept;
import org.openmrs.Patient;
import org.openmrs.PersonAttribute;
import org.openmrs.PersonAttributeType;
import org.openmrs.PersonName;
import org.openmrs.User;
import org.openmrs.api.PersonService;
import org.openmrs.api.context.Context;
import org.openmrs.api.db.DAOException;
import org.openmrs.module.mohbilling.GlobalPropertyConfig;
import org.openmrs.module.mohbilling.businesslogic.*;
import org.openmrs.module.mohbilling.db.BillingDAO;
import org.openmrs.module.mohbilling.model.Transaction;
import org.openmrs.module.mohbilling.model.*;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.mohbilling.utils.Utils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;


/**
 * @author EMR@RBC
 */
@SuppressWarnings("unchecked")
public class HibernateBillingDAO implements BillingDAO {

    /**
     * Logger for this class and subclasses
     */
    protected final Log log = LogFactory.getLog(getClass());

    private SessionFactory sessionFactory;

    /**
     * @return the sessionFactory
     */
    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * @param sessionFactory the sessionFactory to set
     */
    public void setSessionFactory(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getInsurance(org.openmrs .
     * module.mohbilling.model.Insurance)
     */
    @Override
    public Insurance getInsurance(Integer insuranceId) {

        return (Insurance) sessionFactory.getCurrentSession().get(
                Insurance.class, insuranceId);
    }

    private Beneficiary getBeneficiary(Integer beneficiaryId) {
        return (Beneficiary) sessionFactory.getCurrentSession().get(
                Beneficiary.class, beneficiaryId);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO
     * #getInsurancePolicy(org.openmrs.module.mohbilling.model.InsurancePolicy)
     */
    @Override
    public InsurancePolicy getInsurancePolicy(Integer cardId) {

        return (InsurancePolicy) sessionFactory.getCurrentSession().get(
                InsurancePolicy.class, cardId);
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getInsurancePolicyByCardNo(String)
     */
    @Override
    public InsurancePolicy getInsurancePolicyByCardNo(String insuranceCardNo) {

        return (InsurancePolicy) sessionFactory.getCurrentSession()
                .createCriteria(InsurancePolicy.class)
                .add(Restrictions.eq("insuranceCardNo", insuranceCardNo))
                .uniqueResult();
    }

    @Override
    public List<PatientBill> getPatientBillsByPagination(Integer startIndex, Integer pageSize,
                                                         String orderBy, String orderDirection) throws DAOException {

        Criteria criteria = sessionFactory.getCurrentSession()
                .createCriteria(PatientBill.class)
                .setFirstResult(startIndex)
                .setMaxResults(pageSize);

        // Add ordering
        if (orderBy != null) {
            if ("desc".equalsIgnoreCase(orderDirection)) {
                criteria.addOrder(Order.desc(orderBy));
            } else {
                criteria.addOrder(Order.asc(orderBy));
            }
        } else {
            // Default order by createdDate desc
            criteria.addOrder(Order.desc("createdDate"));
        }

        return criteria.list();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getFacilityServicePrice(Integer)
     */
    @Override
    public FacilityServicePrice getFacilityServicePrice(Integer id) {
        return (FacilityServicePrice) sessionFactory.getCurrentSession().get(
                FacilityServicePrice.class, id);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillableServiceByConcept(Concept
     * concept, Insurance insurance)
     */
    @Override
    public BillableService getBillableServiceByConcept(
            FacilityServicePrice price, Insurance insurance) {
        return (BillableService) sessionFactory.getCurrentSession()
                .createCriteria(BillableService.class)
                .add(Restrictions.eq("facilityServicePrice", price))
                .add(Restrictions.eq("retired", false))
                .add(Restrictions.eq("insurance", insurance)).uniqueResult();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#saveFacilityServicePrice(org.openmrs.module.mohbilling.model.FacilityServicePrice)
     */
    @Override
    public void saveFacilityServicePrice(FacilityServicePrice fsp) {
        sessionFactory.getCurrentSession().saveOrUpdate(fsp);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPatientBill(org.openmrs
     * .module.mohbilling.model.PatientBill)
     */
    @Override
    public PatientBill getPatientBill(Integer billId) {

        return (PatientBill) sessionFactory.getCurrentSession().get(
                PatientBill.class, billId);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPatientBill(org.openmrs
     * .module.mohbilling.model.PatientBill)
     */
    @Override
    public ThirdParty getThirdParty(Integer thirdPartyId) {

        return (ThirdParty) sessionFactory.getCurrentSession().get(
                ThirdParty.class, thirdPartyId);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#saveThirdParty(org.openmrs
     * .module.mohbilling.model.ThirdParty)
     */
    @Override
    public void saveThirdParty(ThirdParty thirdParty) {

        sessionFactory.getCurrentSession().saveOrUpdate(thirdParty);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#saveInsurance(org.openmrs
     * .module.mohbilling.model.Insurance)
     */
    @Override
    public void saveInsurance(Insurance insurance) {

        sessionFactory.getCurrentSession().saveOrUpdate(insurance);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#saveInsurancePolicy(org.openmrs
     * .module.mohbilling.model.InsurancePolicy)
     */
    @Override
    public void saveInsurancePolicy(InsurancePolicy card) {

        //if (getInsurancePolicyByCardNo(card.getInsuranceCardNo()) == null)
        sessionFactory.getCurrentSession().saveOrUpdate(card);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#savePatientBill(org.openmrs
     * .module.mohbilling.model.PatientBill)
     */
    @Override
    public void savePatientBill(PatientBill bill) {

        sessionFactory.getCurrentSession().saveOrUpdate(bill);
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllInsurancePolicies()
     */
    @Override
    public List<InsurancePolicy> getAllInsurancePolicies() {

        return sessionFactory.getCurrentSession()
                .createCriteria(InsurancePolicy.class).list();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllInsurances()
     */
    @Override
    public List<Insurance> getAllInsurances() throws DAOException {

        return sessionFactory.getCurrentSession()
                .createCriteria(Insurance.class)
                .addOrder(Order.asc("category")).list();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllPatientBills()
     */
    @Override
    public List<PatientBill> getAllPatientBills() throws DAOException {

        return sessionFactory.getCurrentSession()
                .createCriteria(PatientBill.class).list();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllFacilityServicePrices()
     */
    @Override
    public List<ServiceCategory> getAllServiceCategories() throws DAOException {

        return sessionFactory.getCurrentSession()
                .createCriteria(ServiceCategory.class).list();
    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllFacilityServicePrices()
     */
    @Override
    public List<FacilityServicePrice> getAllFacilityServicePrices()
            throws DAOException {

        return sessionFactory.getCurrentSession()
                .createCriteria(FacilityServicePrice.class)
                .add(Restrictions.eq("retired", false)).list();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllBillableServices()
     */
    @Override
    public List<BillableService> getAllBillableServices() {
        return sessionFactory.getCurrentSession()
                .createCriteria(BillableService.class).list();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllThirdParties()
     */
    @Override
    public List<ThirdParty> getAllThirdParties() {

        return sessionFactory.getCurrentSession()
                .createCriteria(ThirdParty.class)
                .add(Restrictions.eq("voided", false)).list();
    }

    @Override
    public Float getPaidAmountPerInsuranceAndPeriod(Insurance insurance,
                                                    Date startDate, Date endDate) {

        Session session = sessionFactory.getCurrentSession();
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        SQLQuery amount = session
                .createSQLQuery("SELECT sum(paid_amount) FROM moh_bill_recovery  where insurance_id = "
                        + insurance.getInsuranceId()
                        + " and start_period = '"
                        + formatter.format(startDate)
                        + "' and end_period = '"
                        + formatter.format(endDate) + "';");
        if (amount.list().size() > 0 && amount.list().get(0) != null) {
            return Float.valueOf(amount.list().get(0) + "");
        }
        return Float.valueOf(0 + "");
    }

    public List<Recovery> getAllPaidAmountPerInsuranceAndPeriod(
            Insurance insurance, Date startDate, Date endDate) {

        Session session = sessionFactory.getCurrentSession();
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        SQLQuery amount = session
                .createSQLQuery("SELECT recovery_id,insurance_id,start_period,"
                        + "end_period,paid_amount,payement_date "
                        + "FROM moh_bill_recovery  WHERE insurance_id =  "
                        + insurance.getInsuranceId() + " AND start_period >= '"
                        + formatter.format(startDate) + "' AND end_period <= '"
                        + formatter.format(endDate) + "';");

        List<Object[]> amounts = amount.list();
        List<Recovery> recoveries = new ArrayList<Recovery>();

        for (Object[] ob : amounts) {
            Recovery recovery = new Recovery();

            recovery.setRecoveryId((Integer) ob[0]);
            int insuranceId = (Integer) ob[1];
            recovery.setInsuranceId(getInsurance(insuranceId));

            recovery.setStartPeriod((Date) ob[2]);
            recovery.setEndPeriod((Date) ob[3]);
            String paidAmountStr = ob[4].toString();
            recovery.setPaidAmount(new BigDecimal(Float
                    .parseFloat(paidAmountStr)));
            recovery.setPaymentDate((Date) ob[5]);

            recoveries.add(recovery);
        }

        return recoveries;

    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#buildCohort(org.openmrs.module.mohbilling.model.Insurance,
     * Date, Date, Integer, String)
     */
    @Override
    public List<PatientBill> billCohortBuilder(Insurance insurance,
                                               Date startDate, Date endDate, Integer patientId,
                                               String serviceName, String billStatus, String billCollector) {

        Session session = sessionFactory.getCurrentSession();
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch
                .append("SELECT pb.* FROM moh_bill_patient_bill pb "
                        + "inner join moh_bill_beneficiary b on pb.beneficiary_id = b.beneficiary_id ");

        if (patientId != null)
            combinedSearch
                    .append(" and b.patient_id = " + patientId.intValue());

        combinedSearch
                .append(" inner join moh_bill_patient_service_bill psb on pb.patient_bill_id = psb.patient_bill_id " +
                        "and psb.voided = 0 "
                        + " inner join moh_bill_billable_service bs on psb.billable_service_id = bs" +
                        ".billable_service_id "
                        + " inner join moh_bill_insurance i on bs.insurance_id = i.insurance_id ");

        if (insurance != null)
            combinedSearch.append(" and i.insurance_id =  "
                    + insurance.getInsuranceId().intValue());

        combinedSearch.append(" WHERE 1 = 1 ");

        if (billCollector != null && !billCollector.equals(""))
            combinedSearch.append(" and pb.creator =  " + billCollector);

        if (startDate != null && endDate != null)
            combinedSearch.append(" and pb.created_date >= '"
                    + formatter.format(startDate)
                    + " 00:00:00' and pb.created_date <= '"
                    + formatter.format(endDate) + " 23:59:59' ");

        if (startDate != null && endDate == null)
            combinedSearch.append(" and pb.created_date >= '"
                    + formatter.format(startDate) + " 00:00:00' ");

        if (startDate == null && endDate != null)
            combinedSearch.append(" and pb.created_date <= '"
                    + formatter.format(endDate) + " 23:59:59' ");

        if (billStatus != null && !billStatus.equals(""))
            combinedSearch.append(" AND pb.status = '" + billStatus + "' ");

        combinedSearch.append(" GROUP BY pb.patient_bill_id;");


        List<PatientBill> patientBills = session
                .createSQLQuery(combinedSearch.toString())
                .addEntity("pb", PatientBill.class).list();

        System.out.println("_____________________ BILL QUERY __________\n"
                + combinedSearch.toString());
        return patientBills;
    }

    @Override
    public List<BillPayment> paymentsCohortBuilder(Insurance insurance,
                                                   Date startDate, Date endDate, Integer patientId,
                                                   String serviceName, String billStatus, String billCollector) {
        Session session = sessionFactory.getCurrentSession();
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch
                .append(" SELECT pay.* FROM moh_bill_payment pay "
                        + "inner join moh_bill_patient_bill pb on pay.patient_bill_id = pb.patient_bill_id "
                        + " INNER JOIN moh_bill_beneficiary b ON pb.beneficiary_id = b.beneficiary_id ");
        if (patientId != null)
            combinedSearch
                    .append(" AND b.patient_id = " + patientId.intValue());

        combinedSearch
                .append(" inner join moh_bill_patient_service_bill psb on pb.patient_bill_id = psb.patient_bill_id "
                        + " inner join moh_bill_billable_service bs on psb.billable_service_id = bs" +
                        ".billable_service_id "
                        + " inner join moh_bill_insurance i on bs.insurance_id = i.insurance_id ");

        if (insurance != null)
            combinedSearch.append(" and i.insurance_id =  "
                    + insurance.getInsuranceId().intValue());

        combinedSearch
                .append(" inner join moh_bill_service_category sc on bs.service_category_id = sc.service_category_id " +
                        "WHERE 1 = 1");

        if (billCollector != null && !billCollector.equals(""))
            combinedSearch.append(" AND pay.creator =  " + billCollector);

        if (startDate != null && endDate != null)
            combinedSearch.append(" and pay.created_date >= '"
                    + formatter.format(startDate)
                    + "' and pay.created_date <= '" + formatter.format(endDate)
                    + "' ");

        if (startDate != null && endDate == null)
            combinedSearch.append(" and pay.created_date >= '"
                    + formatter.format(startDate) + "' ");

        if (startDate == null && endDate != null)
            combinedSearch.append(" and pay.created_date <= '"
                    + formatter.format(endDate) + "' ");

        // payment status
        if (billStatus != null && !billStatus.equals(""))
            if (!billStatus.equals("0"))// when it's "0" it does affect the
                // query...
                combinedSearch.append(" AND pb.status = '" + billStatus + "'");

        combinedSearch.append(" GROUP BY bill_payment_id");


        List<BillPayment> billPayments = session
                .createSQLQuery(combinedSearch.toString())
                .addEntity("pay", BillPayment.class).list();


        return billPayments;
    }

    /**
     * Gets all corresponding patient service bills matching the parameters
     *
     * @param patientBill
     * @param serviceName
     * @return
     */
    private Set<PatientServiceBill> getBillItems(PatientBill patientBill,
                                                 String serviceName) {

        List<PatientServiceBill> services = new ArrayList<PatientServiceBill>();
        Session session = sessionFactory.getCurrentSession();
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch
                .append("SELECT DISTINCT psb.patient_service_bill_id,psb.service_date,"
                        + "psb.unit_price,psb.quantity,psb.service_other,"
                        + "psb.service_other_description,psb.created_date,"
                        + "psb.voided,psb.voided_date,psb.void_reason,"
                        + "psb.billable_service_id,psb.patient_bill_id, "
                        + "psb.voided_by,psb.creator FROM moh_bill_patient_service_bill psb ");
        combinedSearch
                .append(" INNER JOIN moh_bill_patient_bill pb ON pb.patient_bill_id = psb.patient_bill_id"
                        + " INNER JOIN moh_bill_billable_service bs ON bs.billable_service_id = psb" +
                        ".billable_service_id "
                        + " INNER JOIN moh_bill_service_category sc ON sc.service_category_id = bs.service_category_id "
                        + " WHERE psb.voided = 0");

        if (serviceName != null && !serviceName.equals(""))
            combinedSearch.append(" AND sc.name LIKE '" + serviceName + "'");

        if (patientBill != null)
            combinedSearch.append(" AND psb.patient_bill_id = "
                    + patientBill.getPatientBillId());

        combinedSearch.append(";");

        List<Object[]> billItems = session.createSQLQuery(
                combinedSearch.toString()).list();

        for (Object[] obj : billItems) {
            PatientServiceBill psBill = new PatientServiceBill();

            psBill.setPatientServiceBillId((Integer) obj[0]);
            psBill.setServiceDate((Date) obj[1]);
            psBill.setUnitPrice((BigDecimal) obj[2]);
            psBill.setQuantity((BigDecimal) obj[3]);
            psBill.setServiceOther((String) obj[4]);
            psBill.setServiceOtherDescription((String) obj[5]);
            psBill.setCreatedDate((Date) obj[6]);
            psBill.setVoided(false);
            psBill.setVoidedDate(null);
            psBill.setVoidReason(null);
            psBill.setService(getBillableService((Integer) obj[10]));
            //psBill.setPatientBill(getPatientBill((Integer) obj[11]));
            psBill.setVoidedBy(null);
            psBill.setCreator(Context.getUserService().getUser(
                    (Integer) obj[13]));

            services.add(psBill);
        }

        Set<PatientServiceBill> items = new HashSet<PatientServiceBill>(
                services);

        return items;
    }

    public BillableService getBillableService(Integer billableServiceId) {

        return (BillableService) sessionFactory.getCurrentSession().get(
                BillableService.class, billableServiceId);
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBeneficiaryByPolicyNumber(String)
     */
    @Override
    public Beneficiary getBeneficiaryByPolicyNumber(String policyIdNumber) {

        return (Beneficiary) sessionFactory.getCurrentSession()
                .createCriteria(Beneficiary.class)
                .add(Restrictions.eq("policyIdNumber", policyIdNumber))
                .uniqueResult();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getInsurancePolicyByBeneficiary(org.openmrs.module.mohbilling.model.Beneficiary)
     */
    @Override
    public InsurancePolicy getInsurancePolicyByBeneficiary(
            Beneficiary beneficiary) {

        return (InsurancePolicy) sessionFactory
                .getCurrentSession()
                .createCriteria(InsurancePolicy.class)
                .add(Restrictions.eq("insurancePolicyId", beneficiary
                        .getInsurancePolicy().getInsurancePolicyId()))
                .uniqueResult();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getServiceCategory(Integer)
     */
    @Override
    public ServiceCategory getServiceCategory(Integer id) {

        return (ServiceCategory) sessionFactory.getCurrentSession().get(
                ServiceCategory.class, id);
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillableServiceByCategory(org.openmrs.module.mohbilling.model.ServiceCategory)
     */
    @Override
    public List<BillableService> getBillableServiceByCategory(ServiceCategory sc) {
        return sessionFactory.getCurrentSession()
                .createCriteria(BillableService.class)
                .add(Restrictions.eq("serviceCategory", sc)).list();

    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getFacilityServiceByConcept(org.openmrs.Concept)
     */
    @Override
    public FacilityServicePrice getFacilityServiceByConcept(Concept concept) {

        return (FacilityServicePrice) sessionFactory.getCurrentSession()
                .createCriteria(FacilityServicePrice.class)
                .add(Restrictions.eq("retired", false))
                .add(Restrictions.eq("concept", concept)).uniqueResult();
    }

    @Override
    public List<BillableService> getBillableServicesByFacilityService(
            FacilityServicePrice fsp) {

        return sessionFactory.getCurrentSession()
                .createCriteria(BillableService.class)
                .add(Restrictions.eq("facilityServicePrice", fsp)).list();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillableServicesByInsurance(org.openmrs.module.mohbilling.model.Insurance)
     */
    @Override
    public List<BillableService> getBillableServicesByInsurance(
            Insurance insurance) {

        return sessionFactory.getCurrentSession()
                .createCriteria(BillableService.class)
                .add(Restrictions.eq("insurance", insurance)).list();
    }

    /**
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPolicyIdByPatient(Integer)
     */
    @Override
    public List<String[]> getPolicyIdByPatient(Integer patientId) {

        return (List<String[]>) sessionFactory
                .getCurrentSession()
                .createSQLQuery(
                        "SELECT ins.name, b.policy_id_number,b.insurance_policy_id"
                                + " FROM moh_bill_beneficiary b INNER JOIN moh_bill_insurance_policy ip"
                                + " ON b.insurance_policy_id = ip.insurance_policy_id INNER JOIN moh_bill_insurance ins"
                                + " ON ip.insurance_id = ins.insurance_id WHERE b.patient_id ="
                                + patientId
                                + " AND ins.voided = 0 AND ip.retired = 0 AND b.retired = 0;")
                .list();
    }

    public List<BillPayment> getAllBillPayments() {

        return sessionFactory.getCurrentSession()
                .createCriteria(BillPayment.class).list();

    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillPaymentsByDateAndCollector(java.util.Date, java.util
     * .Date, org.openmrs.User)
     */
    public List<BillPayment> getBillPaymentsByDateAndCollector(Date startDate, Date endDate, User collector) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(BillPayment.class);
        crit.add(Restrictions.between("dateReceived", startDate, endDate));
        crit.add(Restrictions.eq("voided", false));
        if (collector != null)
            crit.add(Restrictions.eq("collector", collector));

        return crit.list();

    }

    /**
     * (non-Javadoc)
     *
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillableServiceByConcept(Concept
     * concept, Insurance insurance)
     */
    @Override
    public ServiceCategory getServiceCategoryByName(String name,
                                                    Insurance insurance) {
        return (ServiceCategory) sessionFactory.getCurrentSession()
                .createCriteria(ServiceCategory.class)
                .add(Restrictions.eq("name", name))
                .add(Restrictions.eq("insurance", insurance)).uniqueResult();
    }

    @Override
    public List<Date> getRevenueDatesBetweenDates(Date startDate, Date endDate) {
        // TODO Auto-generated method stub
        DateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Session session = getSessionFactory().getCurrentSession();
        SQLQuery query = session.createSQLQuery("SELECT date_received FROM moh_bill_payment" +
                " where date_received between '" + sdf.format(startDate) + "' and '" + sdf.format(endDate) + "' ");
        List<Date> dateList = query.list();
        return dateList;

    }


    @Override
    public Object[] getBills(Date startDate, Date endDate, User collector) {

        Criteria crit =
                sessionFactory.getCurrentSession().createCriteria(BillPayment.class).add(Restrictions.between(
                        "createdDate", startDate, endDate));
        //Criteria crit1 = sessionFactory.getCurrentSession().createCriteria(PatientBill.class).add(Restrictions
        // .between("createdDate", startDate, endDate));

        if (collector != null && collector.getUserId() != null) {
            crit.add(Expression.eq("collector", collector));
        }

        List<BillPayment> payments = crit.list();
        List<PatientBill> bills = crit.list();

        Set<PatientBill> patientBillsFullPaids = new HashSet<PatientBill>();
        Double fullReceived = 0.0;
        Double allPartiallypaid = 0.0;

        for (BillPayment pay : payments) {
            //full paid patient bill

            PatientBill pb = pay.getPatientBill();
            if (pb.getStatus().equals("FULLY PAID")) {
                patientBillsFullPaids.add(pay.getPatientBill());

                fullReceived = fullReceived + pay.getAmountPaid().doubleValue();
            }
            if (pb.getStatus().equals("PARTLY PAID")) {
                allPartiallypaid = allPartiallypaid + pay.getAmountPaid().doubleValue();

            }

        }


        //facture object compiled for all facture and set all paid bills at
        //index 0 and received amount .for
        Object[] factureCompiled = new Object[]{patientBillsFullPaids, fullReceived, allPartiallypaid};

        return factureCompiled;
    }


    @Override
    public Map<String, Double> getRevenueByService(Date receivedDate, String[] serviceCategory, String collector,
                                                   Insurance insurance) {
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        Double amountSum = 0.0;

        LinkedHashMap<String, Double> mappedReport = new LinkedHashMap();
        //Map<String, Double> mappedReport = new HashMap<String, Double>();

        Session session = getSessionFactory().getCurrentSession();

        for (String svceCatgory : serviceCategory) {
            StringBuilder strb = new StringBuilder("");
//		   log.info(">>>>>>>>>start >sql query "+strb.toString());

            strb.append("SELECT fsp.category,SUM(((m.unit_price * m.quantity)*(100-ir.rate)/100)) "
                    + " FROM moh_bill_patient_service_bill m "
                    + " inner join moh_bill_billable_service bs on bs.billable_service_id =m.billable_service_id "
                    + " inner join moh_bill_facility_service_price fsp on fsp.facility_service_price_id =bs" +
                    ".facility_service_price_id "
                    + " inner join  moh_bill_patient_bill pb on pb.patient_bill_id=m.patient_bill_id "
                    + " inner join moh_bill_beneficiary bn on pb.beneficiary_id =bn.beneficiary_id "
                    + " inner join  moh_bill_insurance_rate ir on ir.insurance_id=bs.insurance_id "
                    + " inner join moh_bill_insurance_policy ip on ip.insurance_policy_id =bn.insurance_policy_id"
                    + " inner  join  moh_bill_payment pay on pay.patient_bill_id=pb.patient_bill_id "
                    + " where fsp.category like  '%" + svceCatgory + "%' and pay.date_received = '" + formatter.format(receivedDate) + "' ");

            if (insurance != null)
                strb.append(" and ip.insurance_id =  "
                        + insurance.getInsuranceId().intValue());

            if (collector != null && !collector.equals(""))
                strb.append(" AND pay.collector =  " + collector);

            SQLQuery query = session.createSQLQuery(strb.toString());

            List<Object[]> categoryReports = query.list();

//		   DecimalFormat decimalFormat = new DecimalFormat("###.##");

            for (Object[] object : categoryReports) {
                String catg = (String) object[0];
                Double amount = (Double) object[1];

                if (catg != null) {
                    mappedReport.put(catg, ReportsUtil.roundTwoDecimals(amount));
                    amountSum = amountSum + amount;
                }
                if (catg == null) {

                    mappedReport.put(svceCatgory, 0.0);
                    amountSum = amountSum + 0.0;
                }

            }
        }
        mappedReport.put("Total", ReportsUtil.roundTwoDecimals(amountSum));

        return mappedReport;
    }


    @Override
    public List<PatientBill> getPatientBillsByCollector(Date dateReceived, User collector) {
        // TODO Auto-generated method stub

        Criteria crit = sessionFactory.getCurrentSession().createCriteria(BillPayment.class)
                .add(Restrictions.eq("collector", collector))
                .add(Restrictions.eq("dateReceived", dateReceived));

        //Criteria crit = sessionFactory.getCurrentSession().createCriteria(BillPayment.class).add(Restrictions
        // .between("createdDate", startDate, endDate));

        List<BillPayment> payments = crit.list();
        List<PatientBill> bills = new ArrayList<PatientBill>();
        for (BillPayment pay : payments) {
            bills.add(pay.getPatientBill());
        }
        return bills;

    }


    @Override
    public PatientBill getBills(Patient patient, Date startDate, Date endDate) {
        Session session = getSessionFactory().getCurrentSession();
        DateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        String str = "SELECT pb.patient_bill_id FROM moh_bill_patient_bill pb " +
                " inner join moh_bill_beneficiary b on b.beneficiary_id=pb.beneficiary_id " +
                " and pb.created_date between '" + df.format(startDate) + " 00:00:00' and '" + df.format(endDate) +
                " 23:59:00' and b.patient_id=" + patient.getPatientId();

        SQLQuery query = session.createSQLQuery(str);
        List<Object> ob = query.list();
        PatientBill pb = null;
        if (ob != null)
            pb = getPatientBill((Integer) ob.get(0));

        return pb;
    }

    @Override
    public InsuranceRate getInsuranceRateByInsurance(Insurance insurance) {
        // TODO Auto-generated method stub
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(InsuranceRate.class)
                .add(Restrictions.eq("insurance", insurance));
        crit.add(Expression.eq("retired", false));

        InsuranceRate insuranceRate = (InsuranceRate) crit.uniqueResult();
        return insuranceRate;
    }

    @Override
    public List<Beneficiary> getBeneficiaryByCardNumber(String cardNo) {
        // TODO Auto-generated method stub

        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Beneficiary.class)
                .add(Restrictions.eq("policyIdNumber", cardNo));

        return crit.list();
    }

    @Override
    public List<InsurancePolicy> getInsurancePoliciesBetweenTwodates(
            Date startDate, Date endDate) {
        // TODO Auto-generated method stub

        Criteria crit =
                sessionFactory.getCurrentSession().createCriteria(InsurancePolicy.class).add(Restrictions.between(
                        "createdDate", startDate, endDate));

        return crit.list();

    }

    public List<PatientBill> getBillsByBeneficiary(Beneficiary beneficiary, Date startDate, Date endDate) {
        Criteria crit =
                sessionFactory.getCurrentSession().createCriteria(PatientBill.class).add(Restrictions.between(
                        "createdDate", startDate, endDate));

        if (beneficiary != null) {
            crit.add(Expression.eq("beneficiary", beneficiary));
        }
        return crit.list();
    }

    @Override
    public void loadBillables(Insurance insurance) {

        boolean alreadyExecuted = false;
//		if(!alreadyExecuted){
        Insurance rama = Context.getService(BillingService.class).getInsurance(2);
        //Criteria crit = sessionFactory.getCurrentSession().createCriteria(ServiceCategory.class).add(Restrictions
        // .eq("insurance", rama));

        //List<ServiceCategory> ramaSC = crit.list();
        List<Object[]> ramaSC = sessionFactory.getCurrentSession().createSQLQuery("select distinct name,description " +
                "from moh_bill_hop_service").list();
        // map service category to insurance
        System.out.println("HOP Servises size: " + ramaSC.size());
        List<ServiceCategory> serviceCategoryCheckList =
                Context.getService(BillingService.class).getAllServiceCategories();
        for (Object[] sc : ramaSC) {
            ServiceCategory scToMapToInsurance = new ServiceCategory();
            //scToMapToInsurance.setName(sc.getName());
            scToMapToInsurance.setName(sc[0].toString());
            //scToMapToInsurance.setDescription(sc.getDescription());
            scToMapToInsurance.setDescription(sc[1].toString());
            scToMapToInsurance.setCreatedDate(new Date());
            scToMapToInsurance.setRetired(false);
            scToMapToInsurance.setInsurance(insurance);
            scToMapToInsurance.setCreator(Context.getAuthenticatedUser());
            for (ServiceCategory scExisting : serviceCategoryCheckList) {
                if (!(scExisting.getName().toString().equals(sc[0].toString()) && scExisting.getInsurance().getInsuranceId() == insurance.getInsuranceId())) {
                    insurance.addServiceCategory(scToMapToInsurance);
                }
            }
            //System.out.println("Before Saving an Insurance :"+sc[0].toString());
            //insurance.addServiceCategory(scToMapToInsurance);
            Context.getService(BillingService.class).saveInsurance(insurance);
        }
        List<Object[]> baseBillableServices = getBaseBillableServices(insurance);
        List<Object[]> basePharmacyItems = getPharmacyBaseBillableServices(insurance);
        //retrieve billables(acts) from RAMA and add them on new insurance
        BillableService newBS = null;
        for (Object[] b : baseBillableServices) {
            newBS = new BillableService();
            newBS.setInsurance(Context.getService(BillingService.class).getInsurance((Integer) b[0]));
            newBS.setMaximaToPay((BigDecimal) b[1]);
            newBS.setStartDate((Date) b[2]);
            Integer fspId = (Integer) b[3];
            FacilityServicePrice fsp = FacilityServicePriceUtil.getFacilityServicePrice(fspId);
            newBS.setFacilityServicePrice(fsp);
            ServiceCategory sc = getServiceCategory((Integer) b[4]);
            newBS.setServiceCategory(sc);
            newBS.setCreatedDate(new Date());
            newBS.setRetired(false);
            newBS.setCreator(Context.getAuthenticatedUser());
            InsuranceUtil.saveBillableService(newBS);
        }

        //retrieve billables(Pharmacy items) from RAMA and add them on new insurance
        //BillableService newBS = null;
        for (Object[] b : basePharmacyItems) {
            newBS = new BillableService();
            newBS.setInsurance(Context.getService(BillingService.class).getInsurance((Integer) b[0]));
            newBS.setMaximaToPay((BigDecimal) b[1]);
            newBS.setStartDate((Date) b[2]);
            Integer fspId = (Integer) b[3];
            FacilityServicePrice fsp = FacilityServicePriceUtil.getFacilityServicePrice(fspId);
            newBS.setFacilityServicePrice(fsp);
            ServiceCategory sc = getServiceCategory((Integer) b[4]);
            newBS.setServiceCategory(sc);
            newBS.setCreatedDate(new Date());
            newBS.setRetired(false);
            newBS.setCreator(Context.getAuthenticatedUser());
            InsuranceUtil.saveBillableService(newBS);
        }

    }

    @Override
    public List<Object[]> getBaseBillableServices(Insurance i) {
        Session session = getSessionFactory().getCurrentSession();

        StringBuilder bui = new StringBuilder();
        bui.append("select i.insurance_id,");
        bui.append(" CASE ");
        bui.append("");
		/*bui.append(" WHEN i.category = 'MUTUELLE' THEN (full_price/2)");
		bui.append(" WHEN i.category = 'PRIVATE' THEN (full_price*1.25)");
		bui.append(" WHEN i.category = 'NONE' THEN (full_price*1.5)");*/
        bui.append(" WHEN i.category = 'MUTUELLE' THEN (CEIL(full_price*1))");
        bui.append(" WHEN i.category = 'RSSB' THEN (CEIL(full_price*1))");
        bui.append(" WHEN i.category = 'PRIVATE' THEN (CEIL(full_price*1))");
        bui.append(" WHEN i.category = 'EAST_AFRICA' THEN (CEIL(full_price*1))");
        bui.append(" WHEN i.category = 'AFRICA' THEN (CEIL(full_price*1))");
        bui.append(" WHEN i.category = 'INTERNATIONAL' THEN (CEIL(full_price*1))");
        bui.append(" ELSE full_price END as maxima_to_pay,");
        bui.append(" fsp.start_date, fsp.facility_service_price_id, sc.service_category_id, fsp.created_date, fsp" +
                ".retired, fsp.creator ");
        bui.append(" FROM moh_bill_facility_service_price fsp ");
        bui.append(" inner join moh_bill_service_category sc on fsp.category = sc.name ");
        bui.append(" inner join moh_bill_insurance i on sc.insurance_id = i.insurance_id");
        bui.append(" WHERE fsp.category not in ('MEDICAMENTS', 'CONSOMMABLES') and fsp.retired = '0' and i" +
                ".insurance_id in(" + i.getInsuranceId() + ")");


//		log.info("ssssssssssssssssssssssss "+bui.toString());

        SQLQuery query = session.createSQLQuery(bui.toString());
        List<Object[]> ob = query.list();

        return ob;
    }

    @Override
    public List<Object[]> getPharmacyBaseBillableServices(Insurance i) {
        Session session = getSessionFactory().getCurrentSession();

        StringBuilder bui = new StringBuilder();
        bui.append("select i.insurance_id,full_price,");
        bui.append(" fsp.start_date, fsp.facility_service_price_id, sc.service_category_id, fsp.created_date, fsp" +
                ".retired, fsp.creator ");
        bui.append(" FROM moh_bill_facility_service_price fsp ");
        bui.append(" inner join moh_bill_service_category sc on fsp.category = sc.name ");
        bui.append(" inner join moh_bill_insurance i on sc.insurance_id = i.insurance_id");
        bui.append(" WHERE fsp.category in ('MEDICAMENTS', 'CONSOMMABLES') and fsp.retired = '0' and i.insurance_id " +
                "in(" + i.getInsuranceId() + ")");

//		log.info("ssssssssssssssssssssssss "+bui.toString());

        SQLQuery query = session.createSQLQuery(bui.toString());
        List<Object[]> ob = query.list();

        return ob;
    }


    @Override
    public Set<PatientBill> getRefundedBills(Date startDate, Date endDate, User collector) {

        Criteria crit =
                sessionFactory.getCurrentSession().createCriteria(BillPayment.class).add(Restrictions.between(
                        "createdDate", startDate, endDate));
        //Criteria crit1 = sessionFactory.getCurrentSession().createCriteria(PatientBill.class).add(Restrictions
        // .between("createdDate", startDate, endDate));

        if (collector != null && collector.getUserId() != null) {
            crit.add(Expression.eq("collector", collector));
        }

        List<BillPayment> payments = crit.list();

        Set<PatientBill> refundedBills = new HashSet<PatientBill>();


        for (BillPayment pay : payments) {

            PatientBill pb = pay.getPatientBill();
            //if(pb.getBillItems().size()==0)
            refundedBills.add(pb);

        }

        return refundedBills;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#savesaveDepartement(org.openmrs.module.mohbilling.model
     * .Department)
     */
    @Override
    public Department saveDepartement(Department departement) {

        sessionFactory.getCurrentSession().saveOrUpdate(departement);
        return departement;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getDepartement(java.lang.Integer)
     */
    @Override
    public Department getDepartement(Integer departementId) {
        return (Department) sessionFactory.getCurrentSession().get(Department.class, departementId);
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllDepartements()
     */
    @Override
    public List<Department> getAllDepartements() {
        return sessionFactory.getCurrentSession().createCriteria(Department.class).list();
    }

    @Override
    public HopService saveHopService(HopService service) {
        // TODO Auto-generated method stub
        sessionFactory.getCurrentSession().saveOrUpdate(service);
        return service;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllHopServicesByDepartement(org.openmrs.module.mohbilling
     * .model.Department)
     */
    @Override
    public List<HopService> getAllHopService() {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(HopService.class);
        return criteria.list();
    }

    @Override
    public HopService getHopService(Integer serviceId) {
        return (HopService) sessionFactory.getCurrentSession().get(HopService.class, serviceId);
    }

    @Override
    public HopService getHopService(String name) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(HopService.class)
                .add(Restrictions.eq("name", name));

        HopService hopService = (HopService) crit.uniqueResult();
        return hopService;

    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#saveAdmission(org.openmrs.module.mohbilling.model.Admission)
     */
    @Override
    public Admission saveAdmission(Admission admission) {

        sessionFactory.getCurrentSession().saveOrUpdate(admission);
        return admission;
    }

    public Admission getPatientAdmission(Integer admissionid) {
        return (Admission) sessionFactory.getCurrentSession().get(Admission.class, admissionid);
    }

    @Override
    public GlobalBill saveGlobalBill(GlobalBill globalBill) {
        sessionFactory.getCurrentSession().saveOrUpdate(globalBill);
        return globalBill;
    }

    @Override
    public GlobalBill GetGlobalBill(Integer globalBillId) {
        return (GlobalBill) sessionFactory.getCurrentSession().get(GlobalBill.class, globalBillId);
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getGlobalBillByAdmission(org.openmrs.module.mohbilling.model
     * .Admission)
     */
    @Override
    public GlobalBill getGlobalBillByAdmission(Admission admission) {

        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class)
                .add(Restrictions.eq("admission", admission));

        GlobalBill globalBill = (GlobalBill) crit.uniqueResult();
        return globalBill;
    }

    @Override
    public List<Admission> getAdmissionsListByInsurancePolicy(InsurancePolicy ip) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Admission.class)
                .add(Expression.eq("insurancePolicy", ip));
        return crit.list();
    }

    @Override
    public List<Admission> getAdmissionsByAdmissionDate(Date startDate, Date endDate, Insurance insurance,
            Integer insuranceGroupId) {
        List<Integer> groupInsuranceIds = null;
        if (insuranceGroupId != null) {
            InsuranceReportGroup group = getInsuranceReportGroup(insuranceGroupId);
            groupInsuranceIds = group == null ? new ArrayList<Integer>() : group.getInsuranceIds();
            if (groupInsuranceIds.isEmpty()) {
                return new ArrayList<Admission>();
            }
        }
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Admission.class, "admission");
        // voided is NOT NULL boolean in moh_bill_admission
        crit.add(Restrictions.eq("voided", false));
        if (startDate != null) {
            crit.add(Restrictions.ge("admissionDate", startDate));
        }
        if (endDate != null) {
            crit.add(Restrictions.le("admissionDate", endDate));
        }
        boolean filterByGroup = groupInsuranceIds != null;
        boolean filterByInsurance = !filterByGroup && insurance != null;
        if (filterByGroup || filterByInsurance) {
            crit.createAlias("insurancePolicy", "policy");
            crit.createAlias("policy.insurance", "ins");
            if (filterByGroup) {
                crit.add(Restrictions.in("ins.insuranceId", groupInsuranceIds));
            } else {
                crit.add(Restrictions.eq("ins.insuranceId", insurance.getInsuranceId()));
            }
        }
        crit.addOrder(Order.asc("admissionDate"));
        return crit.list();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Admission> getAdmissionsByGlobalBillClosingDate(Date closingDateFrom) {
        if (closingDateFrom == null) {
            return new ArrayList<Admission>();
        }
        // GlobalBill.admission is unique; join from GlobalBill so closing_date filter matches Insurance freshness.
        String hql = "select gb.admission from GlobalBill gb "
                + "where gb.admission is not null "
                + "and (gb.voided = false or gb.voided is null) "
                + "and (gb.admission.voided = false or gb.admission.voided is null) "
                + "and gb.closingDate is not null "
                + "and gb.closingDate >= :closingDateFrom "
                + "order by gb.admission.admissionDate asc";
        Query query = sessionFactory.getCurrentSession().createQuery(hql);
        query.setTimestamp("closingDateFrom", closingDateFrom);
        return query.list();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Admission> getAdmissionsByPatientServiceBillCreatedDate(Date createdDateFrom) {
        if (createdDateFrom == null) {
            return new ArrayList<Admission>();
        }
        // Non-DCP lines only (itemType 2 = DCP), matching Bill/Insurance report ETL inclusion.
        String hql = "select distinct gb.admission from Consommation c, PatientServiceBill psb, GlobalBill gb "
                + "where psb.consommation = c "
                + "and c.globalBill = gb "
                + "and gb.admission is not null "
                + "and (c.voided = false or c.voided is null) "
                + "and (psb.voided = false or psb.voided is null) "
                + "and (gb.voided = false or gb.voided is null) "
                + "and (gb.admission.voided = false or gb.admission.voided is null) "
                + "and psb.createdDate is not null "
                + "and psb.createdDate >= :createdDateFrom "
                + "and (psb.itemType is null or psb.itemType <> 2) "
                + "order by gb.admission.admissionDate asc";
        Query query = sessionFactory.getCurrentSession().createQuery(hql);
        query.setTimestamp("createdDateFrom", createdDateFrom);
        return query.list();
    }

    @Override
    public void saveConsommation(Consommation consommation) {
        sessionFactory.getCurrentSession().saveOrUpdate(consommation);
    }

    @Override
    public void saveInsuranceBill(InsuranceBill ib) {
        sessionFactory.getCurrentSession().saveOrUpdate(ib);

    }

    @Override
    public void saveThirdPartyBill(ThirdPartyBill thirdBill) {
        sessionFactory.getCurrentSession().saveOrUpdate(thirdBill);
    }

    @Override
    public Consommation getConsommation(Integer consommationId) {
        return (Consommation) sessionFactory.getCurrentSession().get(Consommation.class, consommationId);
    }

    @Override
    public CashPayment saveCashPayment(CashPayment cashPayment) {
        sessionFactory.getCurrentSession().saveOrUpdate(cashPayment);
        return cashPayment;
    }

    @Override
    public PatientServiceBill saveBilledItem(PatientServiceBill psb) {
        sessionFactory.getCurrentSession().saveOrUpdate(psb);
        return psb;
    }

    @Override
    public PatientServiceBill getPatientServiceBill(Integer patientServiceBillId) {
        return (PatientServiceBill) sessionFactory.getCurrentSession().get(PatientServiceBill.class,
                patientServiceBillId);
    }

    @Override
    public void getPatientServiceBill(BillPayment bp) {
        sessionFactory.getCurrentSession().saveOrUpdate(bp);

    }

    @Override
    public void savePaidServiceBill(PaidServiceBill paidSb) {
        sessionFactory.getCurrentSession().saveOrUpdate(paidSb);

    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllConsommationByGlobalBill(org.openmrs.module.mohbilling
     * .model.GlobalBill)
     */
    @Override
    public List<Consommation> getAllConsommationByGlobalBill(GlobalBill globalBill) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Consommation.class);
        crit.add(Restrictions.eq("globalBill", globalBill));
        // log.info("jjjjjjjjjjJJJJJJJJJJJJJJJJJJJJJJJJJJ "+crit.list());
        return crit.list();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getGlobalBillByBillIdentifier(java.lang.String)
     */
    @Override
    public GlobalBill getGlobalBillByBillIdentifier(String billIdentifier) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class)
                .add(Restrictions.eq("billIdentifier", billIdentifier));

        GlobalBill globalBill = (GlobalBill) crit.uniqueResult();
        return globalBill;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getConsommationsByBeneficiary(org.openmrs.module.mohbilling
     * .model.Beneficiary)
     */
    @Override
    public List<Consommation> getConsommationsByBeneficiary(Beneficiary beneficiary) {
        return sessionFactory.getCurrentSession().createCriteria(Consommation.class)
                .add(Restrictions.eq("beneficiary", beneficiary)).list();
    }


    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#savePatientAccount(org.openmrs.module.mohbilling.model
     * .PatientAccount)
     */
    @Override
    public void savePatientAccount(PatientAccount account) {
        sessionFactory.getCurrentSession().saveOrUpdate(account);
    }

    @Override
    public PatientAccount getPatientAccount(Integer accountId) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(PatientAccount.class)
                .add(Restrictions.eq("patientAccountId", accountId));

        PatientAccount account = (PatientAccount) crit.uniqueResult();
        return account;
    }

    @Override
    public PatientAccount getPatientAccount(Patient patient) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(PatientAccount.class)
                .add(Restrictions.eq("patient", patient));

        PatientAccount account = (PatientAccount) crit.uniqueResult();
        return account;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getBillPayment(java.lang.Integer)
     */
    @Override
    public BillPayment getBillPayment(Integer paymentId) {
        return (BillPayment) sessionFactory.getCurrentSession().get(BillPayment.class, paymentId);
    }

    @Override
    public List<BillPayment> getBillPaymentsByPatientBill(PatientBill patientBill) {
        return sessionFactory.getCurrentSession().createCriteria(BillPayment.class)
        .add(Restrictions.eq("patientBill", patientBill))
        .add(Restrictions.eq("amountPaid", patientBill.getAmount()))
        .list()
        ;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPaidServices(org.openmrs.module.mohbilling.model.BillPayment)
     */
    @Override
    public List<PaidServiceBill> getPaidServices(BillPayment payment) {
        return sessionFactory.getCurrentSession().createCriteria(PaidServiceBill.class)
                .add(Restrictions.eq("billPayment", payment))
                .add(Restrictions.eq("voided", false))
                .list();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getConsommationByPatientBill(org.openmrs.module.mohbilling
     * .model.PatientBill)
     */
    @Override
    public Consommation getConsommationByPatientBill(PatientBill patientBill) {

        return (Consommation) sessionFactory.getCurrentSession()
                .createCriteria(Consommation.class)
                .add(Restrictions.eq("patientBill", patientBill))
                .uniqueResult();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#savePaymentRefund(org.openmrs.module.mohbilling.model
     * .PaymentRefund)
     */
    @Override
    public PaymentRefund savePaymentRefund(PaymentRefund refund) {
        sessionFactory.getCurrentSession().saveOrUpdate(refund);
        return refund;
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPaidServiceBill(java.lang.Integer)
     */
    @Override
    public PaidServiceBill getPaidServiceBill(Integer paidSviceBillid) {
        return (PaidServiceBill) sessionFactory.getCurrentSession().get(PaidServiceBill.class, paidSviceBillid);
    }

    @Override
    public DepositPayment saveDepositPayment(DepositPayment depositPayment) {
        sessionFactory.getCurrentSession().saveOrUpdate(depositPayment);
        return depositPayment;
    }

    @Override
    public List<HopService> getHospitalServicesByDepartment(
            Department department) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(ServiceCategory.class)
                .add(Expression.eq("department", department));
        crit.setProjection(Projections.distinct(Projections.property("hopService")));
        return crit.list();
    }

    public Set<Transaction> getTransactions(PatientAccount acc,
                                            Date startDate, Date endDate, String reason) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Transaction.class);

        if (acc != null) {
            crit.add(Expression.eq("patientAccount", acc));
        }
        if (reason != null) {
            crit.add(Expression.eq("reason", reason));
        }
        if (startDate != null) {
            crit.add(Expression.ge("transactionDate", startDate));
        }
        if (endDate != null) {
            crit.add(Expression.le("transactionDate", endDate));
        }
        crit.addOrder(Order.desc("transactionDate"));
        //crit.list() is a set, the following codes serve to convert the set to the list
        //a set cannot be ordered on display
        //List<Transaction> list = new ArrayList<Transaction>(crit.list());
        return (Set<Transaction>) crit.list();

    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getTransactionById(java.lang.Integer)
     */
    @Override
    public Transaction getTransactionById(Integer id) {
        return (Transaction) sessionFactory.getCurrentSession().get(Transaction.class, id);
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getServiceByName(java.lang.String)
     */
    public HopService getServiceByName(String name) {
        return (HopService) sessionFactory.getCurrentSession()
                .createCriteria(HopService.class)
                .add(Restrictions.eq("name", name))
                .uniqueResult();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getPaidItemsByBillPayments(java.util.List)
     */
    @Override
    public List<PaidServiceBill> getPaidItemsByBillPayments(List<BillPayment> payments) {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(PaidServiceBill.class);
        criteria.add(Restrictions.in("billPayment", payments));
        criteria.add(Restrictions.eq("voided", false));
        List<PaidServiceBill> paidItems = new ArrayList<PaidServiceBill>();
        paidItems = criteria.list();

        if(payments.size() > 0){
            Consommation c = ConsommationUtil.getConsommationByPatientBill(payments.get(0).getPatientBill());
            if (c.getGlobalBill().getBillIdentifier().substring(0, 4).equals("bill")) {
                paidItems = BillPaymentUtil.getOldPaidItems(payments);
            }
        }
        //List<PaidServiceBill> oldItems = BillPaymentUtil.getOldPaidItems(payments);
//	      		if(oldItems!=null){
//	      				for (PaidServiceBill ps : oldItems) {
//	      					Consommation consommation = ps.getBillItem().getConsommation();
//	    	      			if(consommation.getGlobalBill().getBillIdentifier().substring(0, 4).equals("bill")){
//	    	      				paidItems.add(ps);
//						     }
//	      			     }
//		         }
        return paidItems;

    }

    @Override
    public List<PatientServiceBill> getBillItemsByCategory(
            Consommation consommation, HopService service) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(PatientServiceBill.class);
        if (consommation != null)
            crit.add(Expression.eq("consommation", consommation));
        if (service != null)
            crit.add(Expression.eq("hopService", service));

        return crit.list();
    }

    @Override
    public List<PatientServiceBill> getBillItemsByGroupedCategories(
            Consommation consommation, List<HopService> services) {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(PatientServiceBill.class);
        criteria.add(Restrictions.eq("consommation", consommation));
        criteria.add(Restrictions.in("hopService", services));
        return criteria.list();
    }

    @Override
    public List<GlobalBill> getGlobalBills(Date date1, Date date2, Insurance insurance) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class)
                .add(Restrictions.between("createdDate", date1, date2))
                .add(Restrictions.eq("closed", true))
                .add(Restrictions.eq("insurance", insurance))
                .addOrder(Order.asc("closingDate"));
        return crit.list();
    }

    @Override
    public InsuranceReport getBillItemsByCategoryFromEtl(Integer insuranceIdentifier, Date startDate, Date endDate) {
        return getBillItemsByCategoryFromEtl(insuranceIdentifier, null, startDate, endDate);
    }

    @Override
    public InsuranceReport getBillItemsByCategoryFromEtl(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate) {
        return loadInsuranceReportFromEtl(insuranceIdentifier, insuranceGroupId, startDate, endDate, null, null,
                null, null);
    }

    @Override
    public InsuranceReport getInsuranceReportForGlobalBillFromEtl(Integer globalBillId) {
        return getInsuranceReportForGlobalBillFromEtl(globalBillId, null, null);
    }

    @Override
    public InsuranceReport getInsuranceReportForGlobalBillFromEtl(Integer globalBillId, Date startDate, Date endDate) {
        if (globalBillId == null) {
            return new InsuranceReport();
        }
        return loadInsuranceReportFromEtl(null, null, startDate, endDate, null, null, null, globalBillId);
    }

    @Override
    public int countInsuranceReportGlobalBills(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate) {
        return countInsuranceReportGlobalBills(insuranceIdentifier, insuranceGroupId, startDate, endDate, null);
    }

    @Override
    public int countInsuranceReportGlobalBills(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate, Collection<Integer> allowedInsuranceIds) {
        if (allowedInsuranceIds != null && allowedInsuranceIds.isEmpty()) {
            return 0;
        }
        boolean filterByGroup = insuranceGroupId != null;
        boolean filterByInsuranceId = !filterByGroup && insuranceIdentifier != null;
        boolean filterAllowed = allowedInsuranceIds != null;
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(InsuranceReportEtlSql
                .reportGlobalBillCountSql(filterByInsuranceId, filterByGroup, filterAllowed));
        if (filterByGroup) {
            query.setInteger(InsuranceGroupSql.PARAM, insuranceGroupId);
        } else if (filterByInsuranceId) {
            query.setInteger("insuranceId", insuranceIdentifier);
        }
        if (filterAllowed) {
            query.setParameterList("allowedInsuranceIds", allowedInsuranceIds);
        }
        query.setParameter("startDate", startDate);
        query.setParameter("endDate", endDate);
        Object value = query.uniqueResult();
        return value != null ? Integer.parseInt(value.toString()) : 0;
    }

    @Override
    public InsuranceReport getInsuranceReportPageFromEtl(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate, int firstGlobalBill, int maxGlobalBills) {
        return getInsuranceReportPageFromEtl(insuranceIdentifier, insuranceGroupId, startDate, endDate,
                firstGlobalBill, maxGlobalBills, null);
    }

    @Override
    public InsuranceReport getInsuranceReportPageFromEtl(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate, int firstGlobalBill, int maxGlobalBills,
            Collection<Integer> allowedInsuranceIds) {
        if (allowedInsuranceIds != null && allowedInsuranceIds.isEmpty()) {
            return new InsuranceReport();
        }
        return loadInsuranceReportFromEtl(insuranceIdentifier, insuranceGroupId, startDate, endDate,
                firstGlobalBill, maxGlobalBills, allowedInsuranceIds, null);
    }

    /**
     * With {@code voucherGlobalBillId} set, returns that voucher. When start and end dates are also set,
     * only Insurance Report rows in that item-created month window are returned.
     */
    private InsuranceReport loadInsuranceReportFromEtl(Integer insuranceIdentifier, Integer insuranceGroupId,
            Date startDate, Date endDate, Integer firstGlobalBill, Integer maxGlobalBills,
            Collection<Integer> allowedInsuranceIds, Integer voucherGlobalBillId) {

        InsuranceReport report = new InsuranceReport();
        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        long startTime = System.nanoTime();
        boolean byGlobalBill = voucherGlobalBillId != null;
        boolean filterByGroup = !byGlobalBill && insuranceGroupId != null;
        boolean filterByInsuranceId = !byGlobalBill && !filterByGroup && insuranceIdentifier != null;
        boolean filterAllowed = !byGlobalBill && allowedInsuranceIds != null;
        boolean paged = !byGlobalBill && firstGlobalBill != null && maxGlobalBills != null;
        boolean voucherPeriod = byGlobalBill && startDate != null && endDate != null;
        SQLQuery billingReportQuery = sessionFactory.getCurrentSession().createSQLQuery(byGlobalBill
                ? InsuranceReportEtlSql.reportByGlobalBillSql(voucherPeriod)
                : InsuranceReportEtlSql.reportSql(filterByInsuranceId, filterByGroup, paged, filterAllowed));
        if (paged) {
            billingReportQuery.setInteger("pageLimit", maxGlobalBills);
            billingReportQuery.setInteger("pageOffset", firstGlobalBill);
        }

        // Column aliases keep the existing report/export mapping stable.
        billingReportQuery.addScalar("admission_date");
        billingReportQuery.addScalar("closing_date");
        billingReportQuery.addScalar("beneficiary_name");
        billingReportQuery.addScalar("household_head_name");
        billingReportQuery.addScalar("family_code");
        billingReportQuery.addScalar("beneficiary_level");
        billingReportQuery.addScalar("card_number");
        billingReportQuery.addScalar("company_name");
        billingReportQuery.addScalar("insurance_name");
        billingReportQuery.addScalar("age");
        billingReportQuery.addScalar("birth_date");
        billingReportQuery.addScalar("gender");
        billingReportQuery.addScalar("primary_identifier");
        billingReportQuery.addScalar("doctor_name");
        billingReportQuery.addScalar("insurance_id");
        billingReportQuery.addScalar("global_bill_id");
        billingReportQuery.addScalar("global_bill_identifier");
        billingReportQuery.addScalar("insurance_rate");
        billingReportQuery.addScalar("insurance_flat_fee");
        billingReportQuery.addScalar("MEDICAMENTS");
        billingReportQuery.addScalar("CONSULTATION");
        billingReportQuery.addScalar("HOSPITALISATION");
        billingReportQuery.addScalar("LABORATOIRE");
        billingReportQuery.addScalar("CONSOMMABLES");
        billingReportQuery.addScalar("AMBULANCE");
        billingReportQuery.addScalar("OXYGENOTHERAPIE");
        billingReportQuery.addScalar("AUTRES");
        billingReportQuery.addScalar("FORMALITES ADMINISTRATIVES");
        billingReportQuery.addScalar("IMAGING");
        billingReportQuery.addScalar("PROCED.");
        billingReportQuery.addScalar("total_100");
        billingReportQuery.addScalar("total_insurance");
        billingReportQuery.addScalar("total_patient");
        billingReportQuery.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        if (filterByGroup) {
            billingReportQuery.setInteger(InsuranceGroupSql.PARAM, insuranceGroupId);
        } else if (filterByInsuranceId) {
            billingReportQuery.setInteger("insuranceId", insuranceIdentifier);
        }
        if (filterAllowed) {
            billingReportQuery.setParameterList("allowedInsuranceIds", allowedInsuranceIds);
        }
        if (byGlobalBill) {
            billingReportQuery.setInteger("globalBillId", voucherGlobalBillId);
        }
        if (!byGlobalBill || voucherPeriod) {
            billingReportQuery.setParameter("startDate", startDate);
            billingReportQuery.setParameter("endDate", endDate);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = billingReportQuery.list();
        double elapsedTimeInSeconds = (System.nanoTime() - startTime) / 1e9;
        log.debug("Loaded " + resultSet.size() + " insurance report rows from the local ETL table in "
                + elapsedTimeInSeconds + " seconds");

        Integer id=1;
        for (Map<String, Object> row : resultSet) {

            Date admissionDate = parseDateSubstring(dateFormat, row.get("admission_date"));
            Date closingDate = parseDateSubstring(dateFormat, row.get("closing_date"));
            String beneficiaryName = getString(row, "beneficiary_name");
            String houseHoldHeadName = getString(row, "household_head_name");
            String familyCode = getString(row, "family_code");
            Integer beneficiaryLevel = getInt(row, "beneficiary_level");
            String cardNumber = getString(row, "card_number");
            String companyName = getString(row, "company_name");
            String insuranceName = getString(row, "insurance_name");
            Integer age = getInt(row, "age");
            Date birthDate = parseDateSubstring(dateFormat, row.get("birth_date"));
            String gender = getString(row, "gender");
            String primaryIdentifier = getString(row, "primary_identifier");
            String doctorName = getString(row, "doctor_name");
            Integer insuranceId = getInt(row, "insurance_id");
            Integer globalBillId = getInt(row, "global_bill_id");
            String globalBillIdentifier = getString(row, "global_bill_identifier");

            // services
            Double medicament = getDouble(row, "MEDICAMENTS");
            Double consultation = getDouble(row, "CONSULTATION");
            Double hospitalisation = getDouble(row, "HOSPITALISATION");
            Double laboratoire = getDouble(row, "LABORATOIRE");
            Double consommables = getDouble(row, "CONSOMMABLES");
            Double ambulance = getDouble(row, "AMBULANCE");
            Double oxygenotherapie = getDouble(row, "OXYGENOTHERAPIE");
            Double autres = getDouble(row, "AUTRES");
            Double formaliteAdministratives = getDouble(row, "FORMALITES ADMINISTRATIVES");
            Double imaging = getDouble(row, "IMAGING");
            Double proced = getDouble(row, "PROCED.");
            Double insuranceRate = getDouble(row, "insurance_rate");
            Double insuranceFlatFee = getDouble(row, "insurance_flat_fee");
            Double total = getDouble(row, "total_100");
            Double totalInsuranceFirm = getDouble(row, "total_insurance");
            Double totalPatient = getDouble(row, "total_patient");

            InsuranceReportItem reportItem = new InsuranceReportItem();
            reportItem.setId(id++);
            reportItem.setAdmissionDate(admissionDate);
            reportItem.setClosingDate(closingDate);
            reportItem.setBeneficiaryName(beneficiaryName);
            reportItem.setHouseholdHeadName(houseHoldHeadName);
            reportItem.setFamilyCode(familyCode);
            reportItem.setBeneficiaryLevel(beneficiaryLevel);
            reportItem.setCardNumber(cardNumber);
            reportItem.setCompanyName(companyName);
            reportItem.setInsuranceName(insuranceName);
            reportItem.setAge(age);
            reportItem.setBirthDate(birthDate);
            reportItem.setGender(gender);
            reportItem.setPatientIdentifier(primaryIdentifier);
            reportItem.setDoctorName(doctorName);
            reportItem.setInsuranceId(insuranceId);
            reportItem.setGlobalBillId(globalBillId);
            reportItem.setGlobalBillIdentifier(globalBillIdentifier);

            reportItem.setMedicament(medicament);
            reportItem.setConsultation(consultation);
            reportItem.setHospitalisation(hospitalisation);
            reportItem.setLaboratoire(laboratoire);
            reportItem.setFormaliteAdministratives(formaliteAdministratives);
            reportItem.setAmbulance(ambulance);
            reportItem.setConsommables(consommables);
            reportItem.setOxygenotherapie(oxygenotherapie);
            reportItem.setAutres(autres);
            reportItem.setImaging(imaging);
            reportItem.setProced(proced);
            reportItem.setTotal100(total);
            reportItem.setTotalInsurance(totalInsuranceFirm);
            reportItem.setTotalPatient(totalPatient);
            reportItem.setCurrentInsuranceRate(insuranceRate.floatValue());
            reportItem.setCurrentInsuranceRateFlatFee(insuranceFlatFee);

            report.addReportItem(reportItem);

            report.addServiceRevenue("MEDICAMENTS", BigDecimal.valueOf(medicament));
            report.addServiceRevenue("CONSULTATION", BigDecimal.valueOf(consultation));
            report.addServiceRevenue("HOSPITALISATION", BigDecimal.valueOf(hospitalisation));
            report.addServiceRevenue("LABORATOIRE", BigDecimal.valueOf(laboratoire));
            report.addServiceRevenue("FORMALITES ADMINISTRATIVES", BigDecimal.valueOf(formaliteAdministratives));
            report.addServiceRevenue("AMBULANCE", BigDecimal.valueOf(ambulance));
            report.addServiceRevenue("CONSOMMABLES", BigDecimal.valueOf(consommables));
            report.addServiceRevenue("OXYGENOTHERAPIE", BigDecimal.valueOf(oxygenotherapie));
            report.addServiceRevenue("AUTRES", BigDecimal.valueOf(autres));
            report.addServiceRevenue("IMAGING", BigDecimal.valueOf(imaging));
            report.addServiceRevenue("PROCED.", BigDecimal.valueOf(proced));

            report.addServiceRevenue("100%", BigDecimal.valueOf(reportItem.getTotal100()));
            report.addServiceRevenue("Insurance", BigDecimal.valueOf(reportItem.getTotalInsurance()));
            report.addServiceRevenue("Patient", BigDecimal.valueOf(reportItem.getTotalPatient()));
        }
        return report;
    }

    @Override
    public int refreshInsuranceReportEtl(Date refreshFrom, String imagingServiceIds, String procedureServiceIds) {
        // Orchestration (window clear + per-GB commits) lives in BillingServiceImpl.
        return 0;
    }

    @Override
    public int refreshInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo,
            String imagingServiceIds, String procedureServiceIds) {
        // Orchestration (list ids + per-GB commits) lives in BillingServiceImpl.
        return 0;
    }

    @Override
    public int refreshInsuranceReportEtlForGlobalBill(Integer globalBillId, String imagingServiceIds,
            String procedureServiceIds, Date etlStartDate) {
        if (globalBillId == null) {
            return 0;
        }
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.deleteByGlobalBillIdSql());
        deleteQuery.setInteger("globalBillId", globalBillId);
        deleteQuery.executeUpdate();

        SQLQuery insertQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.insertByGlobalBillIdRangeSql());
        insertQuery.setInteger("globalBillIdFrom", globalBillId);
        insertQuery.setInteger("globalBillIdTo", globalBillId);
        setInsuranceReportServiceParameters(insertQuery, imagingServiceIds, procedureServiceIds, etlStartDate);
        return insertQuery.executeUpdate();
    }

    @Override
    public int clearInsuranceReportEtlFromRefreshDate(Date refreshFrom) {
        boolean bounded = refreshFrom != null;
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.deleteSql(bounded));
        if (bounded) {
            deleteQuery.setTimestamp("refreshFrom", refreshFrom);
        }
        return deleteQuery.executeUpdate();
    }

    @Override
    public int clearInsuranceReportEtlByGlobalBillIdRange(Integer globalBillIdFrom, Integer globalBillIdTo) {
        if (globalBillIdFrom == null || globalBillIdTo == null) {
            return 0;
        }
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.deleteByGlobalBillIdRangeSql());
        deleteQuery.setInteger("globalBillIdFrom", globalBillIdFrom);
        deleteQuery.setInteger("globalBillIdTo", globalBillIdTo);
        return deleteQuery.executeUpdate();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Integer> listInsuranceReportSourceGlobalBillIds(Integer globalBillIdFrom, Integer globalBillIdTo,
            Date refreshFrom, Date etlStartDate) {
        boolean idBounded = globalBillIdFrom != null && globalBillIdTo != null;
        boolean dateBounded = refreshFrom != null;
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.listSourceGlobalBillIdsSql(idBounded, dateBounded));
        query.setTimestamp("etlStartDate", etlStartDate != null ? etlStartDate : new Date(0L));
        if (idBounded) {
            query.setInteger("globalBillIdFrom", globalBillIdFrom);
            query.setInteger("globalBillIdTo", globalBillIdTo);
        }
        if (dateBounded) {
            query.setTimestamp("refreshFrom", refreshFrom);
        }
        List<Integer> ids = new ArrayList<Integer>();
        List<?> rows = query.list();
        if (rows == null) {
            return ids;
        }
        for (Object row : rows) {
            if (row != null) {
                ids.add(Integer.valueOf(row.toString()));
            }
        }
        return ids;
    }

    @Override
    public int deleteInsuranceReportEtlBeforeStartDate(Date etlStartDate) {
        if (etlStartDate == null) {
            return 0;
        }
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.deleteBeforeEtlStartDateSql());
        deleteQuery.setTimestamp("etlStartDate", etlStartDate);
        return deleteQuery.executeUpdate();
    }

    @Override
    public Date getLatestInsuranceReportEtlClosingDate() {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.latestClosingDateSql())
                .uniqueResult();
        if (value instanceof Date) {
            return (Date) value;
        }
        return parseDateSubstring(new SimpleDateFormat("yyyy-MM-dd"), value);
    }

    @Override
    public Integer getMinimumInsuranceReportSourceGlobalBillId(Date etlStartDate) {
        return getInsuranceReportSourceGlobalBillId(true, etlStartDate);
    }

    @Override
    public Integer getMaximumInsuranceReportSourceGlobalBillId(Date etlStartDate) {
        return getInsuranceReportSourceGlobalBillId(false, etlStartDate);
    }

    private Integer getInsuranceReportSourceGlobalBillId(boolean minimum, Date etlStartDate) {
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(InsuranceReportEtlSql.sourceGlobalBillIdSql(minimum));
        query.setTimestamp("etlStartDate", etlStartDate != null ? etlStartDate : new Date(0L));
        Object value = query.uniqueResult();
        return value != null ? Integer.valueOf(value.toString()) : null;
    }

    @Override
    public List<PaymentRevenue> getCashierReportFromEtl(Date startDate, Date endDate, Integer collectorId,
            String paymentType, String reportType, List<HopService> reportColumns) {
        String normalizedPaymentType = normalizeCashierPaymentType(paymentType);
        Set<Integer> serviceIds = new LinkedHashSet<Integer>();
        if (reportColumns != null) {
            for (HopService reportColumn : reportColumns) {
                if (reportColumn != null && reportColumn.getServiceId() != null) {
                    serviceIds.add(reportColumn.getServiceId());
                }
            }
        }
        boolean includeAllServices = serviceIds.isEmpty() || "All".equals(reportType);
        boolean filterByServices = !includeAllServices;
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(CashierReportEtlSql.reportSql(
                collectorId != null, normalizedPaymentType != null, filterByServices, reportType));
        query.addScalar("bill_payment_id");
        query.addScalar("patient_bill_id");
        query.addScalar("date_received");
        query.addScalar("amount_paid");
        query.addScalar("patient_id");
        query.addScalar("beneficiary_name");
        query.addScalar("patient_identifier");
        query.addScalar("phone_number");
        query.addScalar("transaction_status");
        query.addScalar("invoice_number");
        query.addScalar("initiated_by");
        query.addScalar("initiator_name");
        query.addScalar("service_id");
        query.addScalar("service_name");
        query.addScalar("due_amount");
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        setCashierReportFilters(query, startDate, endDate, collectorId, normalizedPaymentType);

        if (filterByServices) {
            query.setParameterList("serviceIds", serviceIds);
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = query.list();
        Map<Integer, PaymentRevenue> payments = new LinkedHashMap<Integer, PaymentRevenue>();
        Map<Integer, Map<Integer, BigDecimal>> serviceAmounts =
                new HashMap<Integer, Map<Integer, BigDecimal>>();
        Map<Integer, String> availableServices = new TreeMap<Integer, String>();
        for (Map<String, Object> row : rows) {
            Integer paymentId = getInt(row, "bill_payment_id");
            if (paymentId == null) {
                continue;
            }
            if (!payments.containsKey(paymentId)) {
                payments.put(paymentId, cashierPaymentRevenue(row));
                serviceAmounts.put(paymentId, new HashMap<Integer, BigDecimal>());
            }
            Integer serviceId = getInt(row, "service_id");
            if (serviceId != null && serviceId > 0) {
                availableServices.put(serviceId, getString(row, "service_name"));
                Map<Integer, BigDecimal> amounts = serviceAmounts.get(paymentId);
                BigDecimal current = amounts.containsKey(serviceId) ? amounts.get(serviceId) : BigDecimal.ZERO;
                amounts.put(serviceId, current.add(getBigDecimal(row, "due_amount")));
            }
        }

        List<HopService> effectiveReportColumns = cashierReportColumns(
                reportColumns, availableServices, includeAllServices);
        List<PaymentRevenue> result = new ArrayList<PaymentRevenue>();
        for (Map.Entry<Integer, PaymentRevenue> paymentEntry : payments.entrySet()) {
            List<PaidServiceRevenue> revenues = new ArrayList<PaidServiceRevenue>();
            BigDecimal totalDue = BigDecimal.ZERO;
            Map<Integer, BigDecimal> amounts = serviceAmounts.get(paymentEntry.getKey());
            if (effectiveReportColumns != null) {
                for (HopService reportColumn : effectiveReportColumns) {
                    BigDecimal amount = reportColumn != null && reportColumn.getServiceId() != null
                            && amounts.containsKey(reportColumn.getServiceId())
                                    ? amounts.get(reportColumn.getServiceId()) : BigDecimal.ZERO;
                    PaidServiceRevenue revenue = new PaidServiceRevenue();
                    revenue.setService(reportColumn != null ? reportColumn.getName() : "");
                    revenue.setPaidAmount(amount);
                    revenues.add(revenue);
                    totalDue = totalDue.add(amount);
                }
            }
            if (totalDue.compareTo(BigDecimal.ZERO) > 0) {
                PaymentRevenue paymentRevenue = paymentEntry.getValue();
                paymentRevenue.setPaidServiceRevenues(revenues);
                paymentRevenue.setAmount(totalDue);
                result.add(paymentRevenue);
            }
        }
        return result;
    }

    static List<HopService> cashierReportColumns(List<HopService> configuredColumns,
            Map<Integer, String> availableServices, boolean appendAvailableServices) {
        List<HopService> columns = new ArrayList<HopService>();
        Set<Integer> addedServiceIds = new LinkedHashSet<Integer>();
        if (configuredColumns != null) {
            for (HopService configuredColumn : configuredColumns) {
                if (configuredColumn != null && configuredColumn.getServiceId() != null
                        && addedServiceIds.add(configuredColumn.getServiceId())) {
                    columns.add(configuredColumn);
                }
            }
        }
        if (appendAvailableServices && availableServices != null) {
            for (Map.Entry<Integer, String> availableService : availableServices.entrySet()) {
                if (addedServiceIds.add(availableService.getKey())) {
                    HopService column = new HopService();
                    column.setServiceId(availableService.getKey());
                    column.setName(availableService.getValue());
                    columns.add(column);
                }
            }
        }
        return columns;
    }

    @Override
    public BigDecimal getCashierReportTotalPaidFromEtl(Date startDate, Date endDate, Integer collectorId,
            String paymentType) {
        String normalizedPaymentType = normalizeCashierPaymentType(paymentType);
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(CashierReportEtlSql.totalPaidSql(
                collectorId != null, normalizedPaymentType != null));
        setCashierReportFilters(query, startDate, endDate, collectorId, normalizedPaymentType);
        Object value = query.uniqueResult();
        return value != null ? new BigDecimal(value.toString()) : BigDecimal.ZERO;
    }

    @Override
    public int refreshCashierReportEtl(Date refreshFrom) {
        boolean bounded = refreshFrom != null;
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.deleteSql(bounded));
        SQLQuery headerQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.headerInsertSql(bounded));
        SQLQuery serviceQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.serviceInsertSql(bounded));
        if (bounded) {
            deleteQuery.setTimestamp("refreshFrom", refreshFrom);
            headerQuery.setTimestamp("refreshFrom", refreshFrom);
            serviceQuery.setTimestamp("refreshFrom", refreshFrom);
        }
        setCashierReportEtlParameters(headerQuery);
        setCashierReportEtlParameters(serviceQuery);
        int deleted = deleteQuery.executeUpdate();
        int headers = headerQuery.executeUpdate();
        int services = serviceQuery.executeUpdate();
        log.info("Cashier report ETL refresh completed: refreshFrom=" + refreshFrom + ", deleted=" + deleted
                + ", paymentRows=" + headers + ", serviceRows=" + services);
        return headers + services;
    }

    @Override
    public int refreshCashierReportEtlByPaymentIdRange(Integer paymentIdFrom, Integer paymentIdTo) {
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.deleteByPaymentIdRangeSql());
        SQLQuery headerQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.headerInsertByPaymentIdRangeSql());
        SQLQuery serviceQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.serviceInsertByPaymentIdRangeSql());
        setCashierPaymentIdRange(deleteQuery, paymentIdFrom, paymentIdTo);
        setCashierPaymentIdRange(headerQuery, paymentIdFrom, paymentIdTo);
        setCashierPaymentIdRange(serviceQuery, paymentIdFrom, paymentIdTo);
        setCashierReportEtlParameters(headerQuery);
        setCashierReportEtlParameters(serviceQuery);
        int deleted = deleteQuery.executeUpdate();
        int headers = headerQuery.executeUpdate();
        int services = serviceQuery.executeUpdate();
        log.info("Cashier report ETL batch completed: paymentIdFrom=" + paymentIdFrom + ", paymentIdTo="
                + paymentIdTo + ", deleted=" + deleted + ", paymentRows=" + headers + ", serviceRows="
                + services);
        return headers + services;
    }

    @Override
    public Date getLatestCashierReportEtlPaymentDate() {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.latestPaymentDateSql())
                .uniqueResult();
        if (value instanceof Date) {
            return (Date) value;
        }
        return parseDateSubstring(new SimpleDateFormat("yyyy-MM-dd"), value);
    }

    @Override
    public Integer getMaximumCashierReportEtlPaymentId() {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.latestPaymentIdSql())
                .uniqueResult();
        return value != null ? Integer.valueOf(value.toString()) : null;
    }

    @Override
    public Integer getMinimumCashierReportSourcePaymentId() {
        return getCashierReportSourcePaymentId(true);
    }

    @Override
    public Integer getMaximumCashierReportSourcePaymentId() {
        return getCashierReportSourcePaymentId(false);
    }

    private Integer getCashierReportSourcePaymentId(boolean minimum) {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(CashierReportEtlSql.sourcePaymentIdSql(minimum))
                .uniqueResult();
        return value != null ? Integer.valueOf(value.toString()) : null;
    }

    @Override
    public List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
            Integer insuranceGroupId) {
        return getBillReportFromEtl(startDate, endDate, insuranceId, insuranceGroupId, null, null, null);
    }

    @Override
    public List<BillReportItem> getBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId,
            Integer insuranceGroupId, String excludedInsuranceName, Integer firstResult, Integer maxResults) {
        boolean filterGroup = insuranceGroupId != null;
        boolean filterInsuranceId = !filterGroup && insuranceId != null;
        boolean excludeInsurance = excludedInsuranceName != null && !excludedInsuranceName.trim().isEmpty();
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.reportSql(filterInsuranceId, filterGroup, excludeInsurance));
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        bindBillReportEtlFilters(query, startDate, endDate, insuranceId, insuranceGroupId, excludedInsuranceName,
                filterGroup, filterInsuranceId, excludeInsurance);
        if (firstResult != null && firstResult >= 0) {
            query.setFirstResult(firstResult);
        }
        if (maxResults != null && maxResults > 0) {
            query.setMaxResults(maxResults);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        List<BillReportItem> rows = new ArrayList<BillReportItem>(resultSet.size());
        for (Map<String, Object> row : resultSet) {
            rows.add(mapBillReportEtlRow(row));
        }
        return rows;
    }

    @Override
    public BillReportItem getBillReportHeaderFromEtl(Integer globalBillId) {
        if (globalBillId == null) {
            return null;
        }
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.headerByGlobalBillIdSql());
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setInteger("globalBillId", globalBillId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        if (resultSet == null || resultSet.isEmpty()) {
            return null;
        }
        return mapBillReportEtlRow(resultSet.get(0));
    }

    @Override
    public int countBillReportFromEtl(Date startDate, Date endDate, Integer insuranceId, Integer insuranceGroupId,
            String excludedInsuranceName) {
        boolean filterGroup = insuranceGroupId != null;
        boolean filterInsuranceId = !filterGroup && insuranceId != null;
        boolean excludeInsurance = excludedInsuranceName != null && !excludedInsuranceName.trim().isEmpty();
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.reportCountSql(filterInsuranceId, filterGroup, excludeInsurance));
        bindBillReportEtlFilters(query, startDate, endDate, insuranceId, insuranceGroupId, excludedInsuranceName,
                filterGroup, filterInsuranceId, excludeInsurance);
        Object value = query.uniqueResult();
        return value != null ? Integer.parseInt(value.toString()) : 0;
    }

    private static void bindBillReportEtlFilters(SQLQuery query, Date startDate, Date endDate, Integer insuranceId,
            Integer insuranceGroupId, String excludedInsuranceName, boolean filterGroup, boolean filterInsuranceId,
            boolean excludeInsurance) {
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        if (filterGroup) {
            query.setInteger(InsuranceGroupSql.PARAM, insuranceGroupId);
        } else if (filterInsuranceId) {
            query.setInteger("insuranceId", insuranceId);
        }
        if (excludeInsurance) {
            query.setString("excludedInsuranceName", excludedInsuranceName.trim());
        }
    }

    @Override
    public int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
            Integer insuranceGroupId) {
        return countReconciliationBillSummaries(startDate, endDate, insuranceId, insuranceGroupId, null);
    }

    @Override
    public int countReconciliationBillSummaries(Date startDate, Date endDate, Integer insuranceId,
            Integer insuranceGroupId, Collection<Integer> allowedInsuranceIds) {
        if (startDate == null || endDate == null || (allowedInsuranceIds != null && allowedInsuranceIds.isEmpty())) {
            return 0;
        }
        boolean filterGroup = insuranceGroupId != null;
        boolean filterInsuranceId = !filterGroup && insuranceId != null;
        boolean filterAllowed = allowedInsuranceIds != null;
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
                ReconciliationBillSummarySql.countSql(filterInsuranceId, filterGroup, filterAllowed));
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        if (filterGroup) {
            query.setInteger(InsuranceGroupSql.PARAM, insuranceGroupId);
        } else if (filterInsuranceId) {
            query.setInteger("insuranceId", insuranceId);
        }
        if (filterAllowed) {
            query.setParameterList("allowedInsuranceIds", allowedInsuranceIds);
        }
        Object value = query.uniqueResult();
        return value != null ? Integer.parseInt(value.toString()) : 0;
    }

    @Override
    public List<ReconciliationBillSummaryItem> getReconciliationBillSummaries(Date startDate, Date endDate,
            Integer insuranceId, Integer insuranceGroupId, Integer firstResult, Integer maxResults) {
        return getReconciliationBillSummaries(startDate, endDate, insuranceId, insuranceGroupId, firstResult,
                maxResults, null);
    }

    @Override
    public List<ReconciliationBillSummaryItem> getReconciliationBillSummaries(Date startDate, Date endDate,
            Integer insuranceId, Integer insuranceGroupId, Integer firstResult, Integer maxResults,
            Collection<Integer> allowedInsuranceIds) {
        if (startDate == null || endDate == null || (allowedInsuranceIds != null && allowedInsuranceIds.isEmpty())) {
            return Collections.emptyList();
        }
        boolean filterGroup = insuranceGroupId != null;
        boolean filterInsuranceId = !filterGroup && insuranceId != null;
        boolean filterAllowed = allowedInsuranceIds != null;
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
                ReconciliationBillSummarySql.pageSql(filterInsuranceId, filterGroup, filterAllowed));
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        if (filterGroup) {
            query.setInteger(InsuranceGroupSql.PARAM, insuranceGroupId);
        } else if (filterInsuranceId) {
            query.setInteger("insuranceId", insuranceId);
        }
        if (filterAllowed) {
            query.setParameterList("allowedInsuranceIds", allowedInsuranceIds);
        }
        if (firstResult != null && firstResult >= 0) {
            query.setFirstResult(firstResult);
        }
        if (maxResults != null && maxResults > 0) {
            query.setMaxResults(maxResults);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        List<ReconciliationBillSummaryItem> rows = new ArrayList<ReconciliationBillSummaryItem>(resultSet.size());
        for (Map<String, Object> row : resultSet) {
            rows.add(mapReconciliationBillSummaryRow(row));
        }
        return rows;
    }

    @Override
    public ReconciliationBillSummaryItem getReconciliationBillSummaryForGlobalBill(Integer globalBillId) {
        return getReconciliationBillSummaryForGlobalBill(globalBillId, null, null);
    }

    @Override
    public ReconciliationBillSummaryItem getReconciliationBillSummaryForGlobalBill(Integer globalBillId, Date startDate,
            Date endDate) {
        if (globalBillId == null) {
            return null;
        }
        boolean filterPeriod = startDate != null && endDate != null;
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(filterPeriod
                ? ReconciliationBillSummarySql.globalBillSqlInPeriod()
                : ReconciliationBillSummarySql.globalBillSql());
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setInteger("globalBillId", globalBillId);
        if (filterPeriod) {
            query.setTimestamp("startDate", startDate);
            query.setTimestamp("endDate", endDate);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        return resultSet == null || resultSet.isEmpty() ? null : mapReconciliationBillSummaryRow(resultSet.get(0));
    }

    @Override
    public Set<Integer> getRecoveryLockedGlobalBillIds(Collection<Integer> globalBillIds) {
        Set<Integer> locked = new LinkedHashSet<Integer>();
        if (globalBillIds == null || globalBillIds.isEmpty()) {
            return locked;
        }
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(ReconciliationBillSummarySql.recoveryLockedIdsSql());
        query.setParameterList("globalBillIds", globalBillIds);
        @SuppressWarnings("unchecked")
        List<?> rows = query.list();
        if (rows != null) {
            for (Object row : rows) {
                if (row instanceof Number) {
                    locked.add(((Number) row).intValue());
                }
            }
        }
        return locked;
    }

    @Override
    public List<DashboardInsuranceTotal> getDashboardInsuranceTotals(Date startDate, Date endDate) {
        Map<Integer, DashboardInsuranceTotal> byId = new LinkedHashMap<Integer, DashboardInsuranceTotal>();
        if (startDate == null || endDate == null) {
            return Collections.emptyList();
        }
        addDashboardAmounts(byId, ReconciliationBillSummarySql.dashboardBillTotalsSql(), startDate, endDate, true);
        addDashboardAmounts(byId, ReconciliationBillSummarySql.dashboardInsuranceTotalsSql(), startDate, endDate, false);
        List<DashboardInsuranceTotal> totals = new ArrayList<DashboardInsuranceTotal>();
        for (DashboardInsuranceTotal total : byId.values()) {
            if (total.getBillTotal100().compareTo(BigDecimal.ZERO) != 0
                    || total.getInsuranceTotal100().compareTo(BigDecimal.ZERO) != 0) {
                if (total.getInsuranceId() == null && (total.getInsuranceName() == null
                        || total.getInsuranceName().trim().isEmpty())) {
                    total.setInsuranceName(null);
                }
                totals.add(total);
            }
        }
        Collections.sort(totals, new Comparator<DashboardInsuranceTotal>() {
            @Override
            public int compare(DashboardInsuranceTotal left, DashboardInsuranceTotal right) {
                int byAmount = right.getBillTotal100().compareTo(left.getBillTotal100());
                if (byAmount != 0) {
                    return byAmount;
                }
                String leftName = left.getInsuranceName() == null ? "" : left.getInsuranceName();
                String rightName = right.getInsuranceName() == null ? "" : right.getInsuranceName();
                return leftName.compareToIgnoreCase(rightName);
            }
        });
        return totals;
    }

    private void addDashboardAmounts(Map<Integer, DashboardInsuranceTotal> byId, String sql, Date startDate,
            Date endDate, boolean billSide) {
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(sql);
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = query.list();
        if (rows == null) {
            return;
        }
        for (Map<String, Object> row : rows) {
            Integer insuranceId = getInt(row, "insurance_id");
            DashboardInsuranceTotal total = byId.get(insuranceId);
            if (total == null) {
                total = new DashboardInsuranceTotal();
                total.setInsuranceId(insuranceId);
                byId.put(insuranceId, total);
            }
            String name = getString(row, "insurance_name");
            if (name != null && !name.trim().isEmpty()
                    && (total.getInsuranceName() == null || total.getInsuranceName().trim().isEmpty())) {
                total.setInsuranceName(name.trim());
            }
            BigDecimal amount = getBigDecimal(row, "total_amount");
            if (billSide) {
                total.setBillTotal100(amount);
            } else {
                total.setInsuranceTotal100(amount);
            }
        }
    }

    @Override
    public List<ReconciliationBillSummaryItem> getBillReportTotalsByGlobalBillIds(List<Integer> globalBillIds,
            Date startDate, Date endDate) {
        if (globalBillIds == null || globalBillIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Integer, ReconciliationBillSummaryItem> byId =
                new LinkedHashMap<Integer, ReconciliationBillSummaryItem>();
        for (Integer globalBillId : globalBillIds) {
            if (globalBillId == null || byId.containsKey(globalBillId)) {
                continue;
            }
            ReconciliationBillSummaryItem item = new ReconciliationBillSummaryItem();
            item.setGlobalBillId(globalBillId);
            item.setBillTotal100(BigDecimal.ZERO);
            item.setBillCoPayment(BigDecimal.ZERO);
            item.setBillRssb(BigDecimal.ZERO);
            item.setInsuranceTotal100(BigDecimal.ZERO);
            item.setInsuranceCoPayment(BigDecimal.ZERO);
            item.setInsuranceRssb(BigDecimal.ZERO);
            byId.put(globalBillId, item);
        }
        if (byId.isEmpty()) {
            return Collections.emptyList();
        }
        if (startDate == null || endDate == null) {
            return new ArrayList<ReconciliationBillSummaryItem>(byId.values());
        }
        applyVoucherTotals(byId, ReconciliationBillSummarySql.billTotalsByGlobalBillIdsSql(), startDate, endDate, true);
        applyVoucherTotals(byId, ReconciliationBillSummarySql.insuranceTotalsByGlobalBillIdsSql(), startDate, endDate,
                false);
        return new ArrayList<ReconciliationBillSummaryItem>(byId.values());
    }

    private void applyVoucherTotals(Map<Integer, ReconciliationBillSummaryItem> byId, String sql, Date startDate,
            Date endDate, boolean billSide) {
        SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(sql);
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setParameterList("globalBillIds", byId.keySet());
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        if (resultSet == null) {
            return;
        }
        for (Map<String, Object> row : resultSet) {
            ReconciliationBillSummaryItem item = byId.get(getInt(row, "global_bill_id"));
            if (item == null) {
                continue;
            }
            if (billSide) {
                BigDecimal billTotal = getBigDecimal(row, "bill_total_100");
                item.setBillTotal100(billTotal == null ? BigDecimal.ZERO : billTotal);
                BigDecimal billCoPay = getBigDecimal(row, "bill_co_payment");
                item.setBillCoPayment(billCoPay == null ? BigDecimal.ZERO : billCoPay);
                BigDecimal billRssb = getBigDecimal(row, "bill_rssb");
                item.setBillRssb(billRssb == null ? BigDecimal.ZERO : billRssb);
            } else {
                BigDecimal insuranceTotal = getBigDecimal(row, "insurance_total_100");
                item.setInsuranceTotal100(insuranceTotal == null ? BigDecimal.ZERO : insuranceTotal);
                BigDecimal insurancePatient = getBigDecimal(row, "insurance_total_patient");
                item.setInsuranceCoPayment(insurancePatient == null ? BigDecimal.ZERO : insurancePatient);
                BigDecimal insuranceShare = getBigDecimal(row, "insurance_total_insurance");
                item.setInsuranceRssb(insuranceShare == null ? BigDecimal.ZERO : insuranceShare);
            }
        }
    }

    @Override
    public List<ReconciliationMismatchDiagnostic> getReconciliationMismatchDiagnostics(List<Integer> globalBillIds,
            Date startDate, Date endDate, Date etlStartDate) {
        if (globalBillIds == null || globalBillIds.isEmpty() || startDate == null || endDate == null) {
            return Collections.emptyList();
        }
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(ReconciliationBillSummarySql.mismatchDiagnosticsSql());
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setParameterList("globalBillIds", globalBillIds);
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        query.setTimestamp("etlStartDate", etlStartDate != null ? etlStartDate : new Date(0L));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        List<ReconciliationMismatchDiagnostic> diagnostics =
                new ArrayList<ReconciliationMismatchDiagnostic>(resultSet.size());
        for (Map<String, Object> row : resultSet) {
            ReconciliationMismatchDiagnostic diagnostic = new ReconciliationMismatchDiagnostic();
            diagnostic.setGlobalBillId(getInt(row, "global_bill_id"));
            diagnostic.setInsuranceId(getInt(row, "insurance_id"));
            Integer insuranceRows = getInt(row, "insurance_rows");
            diagnostic.setInsuranceRows(insuranceRows == null ? 0 : insuranceRows.intValue());
            diagnostic.setInsuranceTotalAllPeriods(getBigDecimal(row, "insurance_total_all"));
            diagnostic.setInsuranceTotalOutsideWindow(getBigDecimal(row, "insurance_total_outside"));
            diagnostic.setInsuranceRate(getBigDecimal(row, "insurance_rate"));
            diagnostic.setInsuranceFlatFee(getBigDecimal(row, "insurance_flat_fee"));
            diagnostic.setInsuranceLoadedAt(asDate(row.get("insurance_loaded_at")));
            diagnostic.setBillLoadedAt(asDate(row.get("bill_loaded_at")));
            diagnostic.setSourceTotal(getBigDecimal(row, "source_total"));
            diagnostic.setSourceTotalBeforeEtlStart(getBigDecimal(row, "source_total_before_etl_start"));
            Integer withoutQuantity = getInt(row, "items_without_quantity");
            diagnostic.setItemsWithoutQuantity(withoutQuantity == null ? 0 : withoutQuantity.intValue());
            diagnostic.setSourceLastChange(asDate(row.get("source_last_change")));
            diagnostics.add(diagnostic);
        }
        return diagnostics;
    }

    private static ReconciliationBillSummaryItem mapReconciliationBillSummaryRow(Map<String, Object> row) {
        ReconciliationBillSummaryItem item = new ReconciliationBillSummaryItem();
        item.setGlobalBillId(getInt(row, "global_bill_id"));
        item.setAdmissionId(getInt(row, "admission_id"));
        item.setVoucherId(getString(row, "voucher_id"));
        item.setPatientNames(getString(row, "patient_names"));
        item.setPatientIdentifier(getString(row, "patient_id"));
        item.setPatientNid(getString(row, "patient_nid"));
        item.setInsuranceName(getString(row, "insurance_name"));
        item.setAdmissionDate(asDate(row.get("admission_date")));
        item.setDischargeDate(asDate(row.get("discharge_date")));
        Integer itemCount = getInt(row, "item_count");
        item.setItemCount(itemCount == null ? 0 : itemCount.intValue());
        BigDecimal billTotal = getBigDecimal(row, "bill_total_100");
        item.setBillTotal100(billTotal == null ? BigDecimal.ZERO : billTotal);
        BigDecimal billCoPay = getBigDecimal(row, "bill_co_payment");
        item.setBillCoPayment(billCoPay == null ? BigDecimal.ZERO : billCoPay);
        BigDecimal billRssb = getBigDecimal(row, "bill_rssb");
        item.setBillRssb(billRssb == null ? BigDecimal.ZERO : billRssb);
        item.setInsuranceTotal100(getBigDecimal(row, "insurance_total_100"));
        item.setInsuranceCoPayment(getBigDecimal(row, "insurance_total_patient"));
        item.setInsuranceRssb(getBigDecimal(row, "insurance_total_insurance"));
        Object locked = row.get("recovery_locked");
        if (locked instanceof Boolean) {
            item.setRecoveryLocked((Boolean) locked);
        } else if (locked instanceof Number) {
            item.setRecoveryLocked(((Number) locked).intValue() != 0);
        } else if (locked != null) {
            item.setRecoveryLocked("1".equals(locked.toString()) || "true".equalsIgnoreCase(locked.toString()));
        } else {
            item.setRecoveryLocked(Boolean.FALSE);
        }
        return item;
    }

    @Override
    public List<BillInsuranceReconciliationItem> getBillInsuranceReconciliation(Date startDate, Date endDate) {
        if (startDate == null || endDate == null) {
            return Collections.emptyList();
        }
        String excludedInsuranceName = org.apache.commons.lang3.StringUtils.trimToEmpty(
                Context.getAdministrationService().getGlobalProperty(
                        BillingConstants.GLOBAL_PROPERTY_PRIVATE_INSURANCE_NAME, ""));
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(BillInsuranceReconciliationSql.reconciliationSql());
        query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        query.setString("excludedInsuranceName", excludedInsuranceName);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resultSet = query.list();
        List<BillInsuranceReconciliationItem> rows = new ArrayList<BillInsuranceReconciliationItem>(
                resultSet.size());
        int sequence = 1;
        for (Map<String, Object> row : resultSet) {
            BillInsuranceReconciliationItem item = mapBillInsuranceReconciliationRow(row);
            item.setRowNumber(sequence++);
            rows.add(item);
        }
        return rows;
    }

    private static BillInsuranceReconciliationItem mapBillInsuranceReconciliationRow(Map<String, Object> row) {
        BillInsuranceReconciliationItem item = new BillInsuranceReconciliationItem();
        item.setAppearsIn(getString(row, "appears_in"));
        item.setReason(getString(row, "reason"));
        item.setGlobalBillId(getInt(row, "global_bill_id"));
        item.setAdmissionId(getInt(row, "admission_id"));
        item.setVoucherId(getString(row, "voucher_id"));
        item.setAdmissionDate(asDate(row.get("admission_date")));
        item.setClosingDate(asDate(row.get("closing_date")));
        item.setPatientNames(getString(row, "patient_names"));
        item.setPatientId(getString(row, "patient_id"));
        item.setCardNumber(getString(row, "card_number"));
        item.setInsuranceName(getString(row, "insurance_name"));
        Object total = row.get("total_amount");
        if (total != null) {
            item.setTotalAmount(new BigDecimal(total.toString()));
        }
        return item;
    }

    @Override
    public int refreshBillReportEtl(Date refreshFrom) {
        // Caller (service) commits per admission; this method only clears the window once.
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(refreshFrom != null
                        ? BillReportEtlSql.deleteByAdmissionDateSql()
                        : BillReportEtlSql.deleteAllSql());
        if (refreshFrom != null) {
            deleteQuery.setTimestamp("refreshFrom", refreshFrom);
        }
        return deleteQuery.executeUpdate();
    }

    @Override
    public int refreshBillReportEtlByAdmissionIdRange(Integer admissionIdFrom, Integer admissionIdTo,
            Date admissionDateFrom) {
        // Range orchestration moved to the service so each admission can commit separately.
        return 0;
    }

    @Override
    public int refreshBillReportEtlForAdmission(Integer admissionId) {
        return replaceBillReportEtlForAdmission(admissionId, loadBillReportItemsForAdmission(admissionId));
    }

    @Override
    public List<BillReportItem> loadBillReportItemsForAdmission(Integer admissionId) {
        if (admissionId == null) {
            return Collections.emptyList();
        }
        List<Admission> admissions = getAdmissionsByAdmissionIdRange(admissionId, admissionId, null);
        if (admissions == null || admissions.isEmpty()) {
            return Collections.emptyList();
        }
        List<BillReportItem> items = BillReportUtil.buildReportItemsLiveFromAdmissions(admissions);
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }
        return items;
    }

    @Override
    public int replaceBillReportEtlForAdmission(Integer admissionId, List<BillReportItem> items) {
        if (admissionId == null) {
            return 0;
        }
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.deleteByAdmissionIdSql());
        deleteQuery.setInteger("admissionId", admissionId);
        deleteQuery.executeUpdate();
        return insertBillReportEtlRows(items);
    }

    @Override
    public void enqueueReportEtlDirty(Integer admissionId, Integer globalBillId, int debounceSeconds) {
        int admission = admissionId == null || admissionId.intValue() < 0 ? 0 : admissionId.intValue();
        int globalBill = globalBillId == null || globalBillId.intValue() < 0 ? 0 : globalBillId.intValue();
        if (admission == 0 && globalBill == 0) {
            return;
        }
        int debounce = debounceSeconds < 1 ? 15 : debounceSeconds;
        Date queuedAt = new Date();
        Date readyAt = new Date(queuedAt.getTime() + (debounce * 1000L));
        Session session = sessionFactory.getCurrentSession();
        if (admission != 0 && globalBill != 0) {
            SQLQuery dropAdmissionOnly = session.createSQLQuery(ReportEtlDirtySql.deleteAdmissionOnlySql());
            dropAdmissionOnly.setInteger("admissionId", admission);
            dropAdmissionOnly.executeUpdate();
            SQLQuery dropGlobalBillOnly = session.createSQLQuery(ReportEtlDirtySql.deleteGlobalBillOnlySql());
            dropGlobalBillOnly.setInteger("globalBillId", globalBill);
            dropGlobalBillOnly.executeUpdate();
        }
        SQLQuery upsert = session.createSQLQuery(ReportEtlDirtySql.upsertSql());
        upsert.setInteger("admissionId", admission);
        upsert.setInteger("globalBillId", globalBill);
        upsert.setTimestamp("queuedAt", queuedAt);
        upsert.setTimestamp("readyAt", readyAt);
        upsert.setTimestamp("queuedAtUpdate", queuedAt);
        upsert.setTimestamp("readyAtUpdate", readyAt);
        upsert.executeUpdate();
    }

    @Override
    public ReportEtlDirtyMark claimNextReportEtlDirty(int leaseSeconds) {
        Session session = sessionFactory.getCurrentSession();
        SQLQuery select = session.createSQLQuery(ReportEtlDirtySql.claimSelectSql());
        select.addScalar("admission_id", StandardBasicTypes.INTEGER);
        select.addScalar("global_bill_id", StandardBasicTypes.INTEGER);
        select.addScalar("generation", StandardBasicTypes.LONG);
        select.addScalar("attempts", StandardBasicTypes.INTEGER);
        Object raw = select.uniqueResult();
        if (!(raw instanceof Object[])) {
            return null;
        }
        Object[] row = (Object[]) raw;
        if (row[0] == null || row[1] == null || row[2] == null) {
            return null;
        }
        int admission = ((Number) row[0]).intValue();
        int globalBill = ((Number) row[1]).intValue();
        long generation = ((Number) row[2]).longValue();
        int attempts = row[3] == null ? 0 : ((Number) row[3]).intValue();
        int lease = leaseSeconds < 30 ? 30 : leaseSeconds;
        SQLQuery leaseUpdate = session.createSQLQuery(ReportEtlDirtySql.leaseSql());
        leaseUpdate.setInteger("leaseSeconds", lease);
        leaseUpdate.setInteger("admissionId", admission);
        leaseUpdate.setInteger("globalBillId", globalBill);
        leaseUpdate.setLong("generation", generation);
        if (leaseUpdate.executeUpdate() != 1) {
            return null;
        }
        return new ReportEtlDirtyMark(admission, globalBill, generation, attempts);
    }

    @Override
    public boolean completeReportEtlDirty(ReportEtlDirtyMark mark) {
        if (mark == null) {
            return false;
        }
        SQLQuery delete = sessionFactory.getCurrentSession().createSQLQuery(ReportEtlDirtySql.completeSql());
        delete.setInteger("admissionId", mark.getAdmissionId());
        delete.setInteger("globalBillId", mark.getGlobalBillId());
        delete.setLong("generation", mark.getGeneration());
        return delete.executeUpdate() == 1;
    }

    @Override
    public void postponeReportEtlDirty(ReportEtlDirtyMark mark, int backoffSeconds, String error) {
        if (mark == null) {
            return;
        }
        String safe = error == null ? "" : error.replace('\n', ' ').replace('\r', ' ');
        if (safe.length() > 480) {
            safe = safe.substring(0, 480);
        }
        int backoff = backoffSeconds < 5 ? 5 : backoffSeconds;
        SQLQuery update = sessionFactory.getCurrentSession().createSQLQuery(ReportEtlDirtySql.postponeSql());
        update.setInteger("backoffSeconds", backoff);
        update.setString("lastError", safe);
        update.setInteger("admissionId", mark.getAdmissionId());
        update.setInteger("globalBillId", mark.getGlobalBillId());
        update.setLong("generation", mark.getGeneration());
        update.executeUpdate();
    }

    @Override
    public int deleteBillReportEtlBeforeAdmissionDate(Date startDate) {
        if (startDate == null) {
            return 0;
        }
        SQLQuery deleteQuery = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.deleteBeforeAdmissionDateSql());
        deleteQuery.setTimestamp("startDate", startDate);
        return deleteQuery.executeUpdate();
    }

    @Override
    public int deleteBillReportEtlOutsideInsuranceFilter(Collection<Integer> allowedInsuranceIds,
            Collection<Integer> excludedInsuranceIds) {
        Set<Integer> allowed = normalizePositiveIds(allowedInsuranceIds);
        Set<Integer> excluded = normalizePositiveIds(excludedInsuranceIds);
        if (allowed.isEmpty() && excluded.isEmpty()) {
            return 0;
        }
        if (!allowed.isEmpty()) {
            Set<Integer> effective = new LinkedHashSet<Integer>(allowed);
            effective.removeAll(excluded);
            if (effective.isEmpty()) {
                return sessionFactory.getCurrentSession()
                        .createSQLQuery(BillReportEtlSql.deleteAllSql())
                        .executeUpdate();
            }
            SQLQuery deleteOutside = sessionFactory.getCurrentSession()
                    .createSQLQuery(BillReportEtlSql.deleteOutsideInsuranceIdsSql());
            deleteOutside.setParameterList("insuranceIds", effective);
            return deleteOutside.executeUpdate();
        }
        SQLQuery deleteExcluded = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.deleteByInsuranceIdsSql());
        deleteExcluded.setParameterList("insuranceIds", excluded);
        return deleteExcluded.executeUpdate();
    }

    private static Set<Integer> normalizePositiveIds(Collection<Integer> ids) {
        Set<Integer> normalized = new LinkedHashSet<Integer>();
        if (ids == null) {
            return normalized;
        }
        for (Integer id : ids) {
            if (id != null && id.intValue() > 0) {
                normalized.add(id);
            }
        }
        return normalized;
    }

    @Override
    public Date getLatestBillReportEtlAdmissionDate() {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.latestAdmissionDateSql())
                .uniqueResult();
        if (value instanceof Date) {
            return (Date) value;
        }
        return parseDateSubstring(new SimpleDateFormat("yyyy-MM-dd"), value);
    }

    @Override
    public Integer getMaximumBillReportEtlAdmissionId() {
        Object value = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.maximumAdmissionIdSql())
                .uniqueResult();
        return value != null ? Integer.valueOf(value.toString()) : null;
    }

    @Override
    public Integer getMinimumBillReportSourceAdmissionId(Date admissionDateFrom) {
        return getBillReportSourceAdmissionId(true, admissionDateFrom);
    }

    @Override
    public Integer getMaximumBillReportSourceAdmissionId(Date admissionDateFrom) {
        return getBillReportSourceAdmissionId(false, admissionDateFrom);
    }

    @Override
    public List<Admission> getAdmissionsByAdmissionIdRange(Integer admissionIdFrom, Integer admissionIdTo,
            Date admissionDateFrom) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Admission.class);
        crit.add(Restrictions.eq("voided", false));
        if (admissionIdFrom != null) {
            crit.add(Restrictions.ge("admissionId", admissionIdFrom));
        }
        if (admissionIdTo != null) {
            crit.add(Restrictions.le("admissionId", admissionIdTo));
        }
        if (admissionDateFrom != null) {
            crit.add(Restrictions.ge("admissionDate", admissionDateFrom));
        }
        crit.addOrder(Order.asc("admissionId"));
        return crit.list();
    }

    private Integer getBillReportSourceAdmissionId(boolean minimum, Date admissionDateFrom) {
        SQLQuery query = sessionFactory.getCurrentSession()
                .createSQLQuery(BillReportEtlSql.sourceAdmissionIdSql(minimum));
        if (admissionDateFrom == null) {
            throw new IllegalArgumentException("Bill Report ETL source admission query requires startDate");
        }
        query.setTimestamp("startDate", admissionDateFrom);
        Object value = query.uniqueResult();
        return value != null ? Integer.valueOf(value.toString()) : null;
    }

    private static final int BILL_REPORT_ETL_INSERT_BATCH = 40;

    private int insertBillReportEtlRows(final List<BillReportItem> items) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        final List<BillReportItem> valid = new ArrayList<BillReportItem>();
        for (BillReportItem item : items) {
            if (item == null || item.getPatientServiceBillId() == null || item.getAdmissionId() == null
                    || item.getAdmissionDate() == null) {
                continue;
            }
            valid.add(item);
        }
        if (valid.isEmpty()) {
            return 0;
        }
        sessionFactory.getCurrentSession().doWork(new Work() {
            @Override
            public void execute(Connection connection) throws SQLException {
                PreparedStatement statement = connection.prepareStatement(BillReportEtlSql.insertJdbcSql());
                try {
                    int pending = 0;
                    for (BillReportItem item : valid) {
                        bindBillReportEtlInsert(statement, item);
                        statement.addBatch();
                        pending++;
                        if (pending >= BILL_REPORT_ETL_INSERT_BATCH) {
                            statement.executeBatch();
                            statement.clearBatch();
                            pending = 0;
                        }
                    }
                    if (pending > 0) {
                        statement.executeBatch();
                    }
                } finally {
                    statement.close();
                }
            }
        });
        return valid.size();
    }

    private static void bindBillReportEtlInsert(PreparedStatement statement, BillReportItem item) throws SQLException {
        int i = 1;
        setInteger(statement, i++, item.getPatientServiceBillId());
        setInteger(statement, i++, item.getAdmissionId());
        setInteger(statement, i++, item.getVisitId());
        setInteger(statement, i++, item.getGlobalBillId());
        setInteger(statement, i++, item.getConsommationId());
        setTimestamp(statement, i++, item.getAdmissionDate());
        setTimestamp(statement, i++, item.getDischargeDate());
        setTimestamp(statement, i++, item.getVisitStartDate());
        setTimestamp(statement, i++, item.getVisitEndDate());
        setString(statement, i++, item.getAdmissionStatus());
        setString(statement, i++, item.getWardType());
        setInteger(statement, i++, item.getInsuranceId());
        setString(statement, i++, item.getInsuranceCategory());
        setString(statement, i++, item.getInsuranceName());
        setString(statement, i++, item.getCardNumber());
        setString(statement, i++, item.getVoucherId());
        setString(statement, i++, item.getPatientId());
        setString(statement, i++, item.getPatientNames());
        setString(statement, i++, item.getPatientNid());
        setString(statement, i++, item.getHouseholdHeadNid());
        setString(statement, i++, item.getPatientPhoneNumber());
        setString(statement, i++, item.getPaymentPhoneNumber());
        setTimestamp(statement, i++, item.getPatientDob());
        setString(statement, i++, item.getPatientGender());
        setString(statement, i++, item.getSocialRegistryLevel());
        setString(statement, i++, item.getProviderName());
        setString(statement, i++, item.getProviderQualification());
        setString(statement, i++, item.getProviderPhoneNumber());
        setString(statement, i++, item.getProviderRegistrationNumber());
        setString(statement, i++, item.getPrimaryWorkingDiagnosis());
        setString(statement, i++, item.getPrimaryConfirmedByLabImaging());
        setString(statement, i++, item.getIcd11Code());
        setTimestamp(statement, i++, item.getItemDate());
        setString(statement, i++, item.getProductName());
        setString(statement, i++, item.getProductCode());
        setString(statement, i++, item.getProductType());
        setString(statement, i++, item.getProductCategory());
        setString(statement, i++, item.getProductUnit());
        setDecimal(statement, i++, item.getProductQuantity());
        setDecimal(statement, i++, item.getProductCost());
        setDecimal(statement, i++, item.getCoPayment());
        setDecimal(statement, i++, item.getRssbPayment());
        setDecimal(statement, i++, item.getTotalInvoice());
        setString(statement, i++, item.getTransferAvailable());
        setString(statement, i++, item.getTransferId());
        setString(statement, i++, item.getTransferValidity());
    }

    private static void setInteger(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, value.intValue());
        }
    }

    private static void setTimestamp(PreparedStatement statement, int index, Date value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.TIMESTAMP);
        } else {
            statement.setTimestamp(index, new Timestamp(value.getTime()));
        }
    }

    private static void setDecimal(PreparedStatement statement, int index, BigDecimal value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DECIMAL);
        } else {
            statement.setBigDecimal(index, value);
        }
    }

    private static void setString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private static BillReportItem mapBillReportEtlRow(Map<String, Object> row) {
        BillReportItem item = new BillReportItem();
        item.setPatientServiceBillId(getInt(row, "patient_service_bill_id"));
        item.setAdmissionId(getInt(row, "admission_id"));
        item.setVisitId(getInt(row, "visit_id"));
        item.setGlobalBillId(getInt(row, "global_bill_id"));
        item.setConsommationId(getInt(row, "consommation_id"));
        item.setAdmissionDate(asDate(row.get("admission_date")));
        item.setDischargeDate(asDate(row.get("discharge_date")));
        item.setVisitStartDate(asDate(row.get("visit_start_date")));
        item.setVisitEndDate(asDate(row.get("visit_end_date")));
        item.setAdmissionStatus(getString(row, "admission_status"));
        item.setWardType(getString(row, "ward_type"));
        item.setInsuranceId(getInt(row, "insurance_id"));
        item.setInsuranceCategory(getString(row, "insurance_category"));
        item.setInsuranceName(getString(row, "insurance_name"));
        item.setCardNumber(getString(row, "card_number"));
        item.setVoucherId(getString(row, "voucher_id"));
        item.setPatientId(getString(row, "patient_id"));
        item.setPatientNames(getString(row, "patient_names"));
        item.setPatientNid(getString(row, "patient_nid"));
        item.setHouseholdHeadNid(getString(row, "household_head_nid"));
        item.setPatientPhoneNumber(getString(row, "patient_phone"));
        item.setPaymentPhoneNumber(getString(row, "payment_phone"));
        item.setPatientDob(asDate(row.get("patient_dob")));
        item.setPatientGender(getString(row, "patient_gender"));
        item.setSocialRegistryLevel(getString(row, "social_registry_level"));
        item.setProviderName(getString(row, "provider_name"));
        item.setProviderQualification(getString(row, "provider_qualification"));
        item.setProviderPhoneNumber(getString(row, "provider_phone"));
        item.setProviderRegistrationNumber(getString(row, "provider_registration"));
        item.setPrimaryWorkingDiagnosis(getString(row, "primary_diagnosis"));
        item.setPrimaryConfirmedByLabImaging(getString(row, "confirmed_by_lab_imaging"));
        item.setIcd11Code(getString(row, "icd11_code"));
        item.setItemDate(asDate(row.get("item_date")));
        item.setProductName(getString(row, "product_name"));
        item.setProductCode(getString(row, "product_code"));
        item.setProductType(getString(row, "product_type"));
        item.setProductCategory(getString(row, "product_category"));
        item.setProductUnit(getString(row, "product_unit"));
        item.setProductQuantity(getBigDecimal(row, "product_quantity"));
        item.setProductCost(getBigDecimal(row, "product_cost"));
        item.setCoPayment(getBigDecimal(row, "co_payment"));
        item.setRssbPayment(getBigDecimal(row, "rssb_payment"));
        item.setTotalInvoice(getBigDecimal(row, "total_invoice"));
        item.setTransferAvailable(getString(row, "transfer_available"));
        item.setTransferId(getString(row, "transfer_id"));
        item.setTransferValidity(getString(row, "transfer_validity"));
        return item;
    }

    private static Date asDate(Object value) {
        if (value instanceof Date) {
            return (Date) value;
        }
        return parseDateSubstring(new SimpleDateFormat("yyyy-MM-dd"), value);
    }

	private static void setCashierReportFilters(SQLQuery query, Date startDate, Date endDate,
			Integer collectorId, String paymentType) {
		query.setTimestamp("startDate", startDate);
		query.setTimestamp("endDate", endDate);
		if (collectorId != null) {
			query.setInteger("collectorId", collectorId);
		}
		if (paymentType != null) {
			query.setString("paymentType", paymentType);
		}
	}

	private static void setCashierPaymentIdRange(SQLQuery query, Integer paymentIdFrom, Integer paymentIdTo) {
		query.setInteger("paymentIdFrom", paymentIdFrom);
		query.setInteger("paymentIdTo", paymentIdTo);
	}

	private static String normalizeCashierPaymentType(String paymentType) {
		if ("cashPayment".equals(paymentType) || "CASH".equals(paymentType)) {
			return "CASH";
		}
		if ("depositPayment".equals(paymentType) || "DEPOSIT".equals(paymentType)) {
			return "DEPOSIT";
		}
		return null;
	}

	private static PaymentRevenue cashierPaymentRevenue(Map<String, Object> row) {
		BillPayment payment = new BillPayment();
		payment.setBillPaymentId(getInt(row, "bill_payment_id"));
		payment.setDateReceived(getDate(row, "date_received"));
		payment.setAmountPaid(getBigDecimal(row, "amount_paid"));
		String invoiceNumber = getString(row, "invoice_number");
		payment.setInvoiceNumber(invoiceNumber);

		PatientBill patientBill = new PatientBill();
		patientBill.setPatientBillId(getInt(row, "patient_bill_id"));
		patientBill.setPhoneNumber(getString(row, "phone_number"));
		patientBill.setTransactionStatus(getString(row, "transaction_status"));
		patientBill.setInvoiceNumber(invoiceNumber);
		Integer initiatedById = getInt(row, "initiated_by");
		if (initiatedById != null) {
			User initiatedBy = new User();
			initiatedBy.setUserId(initiatedById);
			patientBill.setInitiatedBy(initiatedBy);
		}
		payment.setPatientBill(patientBill);

		Patient patient = new Patient(getInt(row, "patient_id"));
		String beneficiaryName = getString(row, "beneficiary_name");
		PersonName personName = new PersonName(beneficiaryName != null ? beneficiaryName : "", null, null);
		personName.setPreferred(true);
		patient.addName(personName);
		Beneficiary beneficiary = new Beneficiary();
		beneficiary.setPatient(patient);

		PaymentRevenue paymentRevenue = new PaymentRevenue();
		paymentRevenue.setPayment(payment);
		paymentRevenue.setBeneficiary(beneficiary);
		paymentRevenue.setPatientIdentifier(getString(row, "patient_identifier"));
		paymentRevenue.setInitiatorName(getString(row, "initiator_name"));
		return paymentRevenue;
	}

	private static Date getDate(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value instanceof Date ? (Date) value : null;
	}

	private static BigDecimal getBigDecimal(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value != null ? new BigDecimal(value.toString()) : BigDecimal.ZERO;
	}

	private static void setInsuranceReportServiceParameters(SQLQuery query, String imagingServiceIds,
			String procedureServiceIds, Date etlStartDate) {
		query.setString("imagingServiceIds", imagingServiceIds);
		query.setString("procedureServiceIds", procedureServiceIds);
		query.setInteger("primaryIdentifierTypeId", InsurancePolicyUtil
				.getPrimaryPatientIdentiferType().getPatientIdentifierTypeId());
		query.setTimestamp("etlStartDate", etlStartDate != null ? etlStartDate : new Date(0L));
	}

	private static void setCashierReportEtlParameters(SQLQuery query) {
		query.setInteger("primaryIdentifierTypeId", InsurancePolicyUtil
				.getPrimaryPatientIdentiferType().getPatientIdentifierTypeId());
	}

    private static Integer getInt(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return (v != null) ? Integer.parseInt(v.toString()) : null;
    }

    private static String getString(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return (v != null) ? v.toString() : null;
    }

    private static Double getDouble(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return (v != null) ? Double.parseDouble(v.toString()) : 0.0;
    }

    private static Date parseDateSubstring(DateFormat dateFormat, Object value) {
        if (value == null) return null;
        String s = value.toString();
        if (s.length() < 10) return null;
        try {
            return dateFormat.parse(s.substring(0, 10));
        } catch (ParseException e) {
            LogFactory.getLog(HibernateBillingDAO.class).warn("Failed to parse date: " + s, e);
            return null;
        }
    }

    @Override
    public List<GlobalBill> getGlobalBills() {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class);
        return crit.list();
    }

    @Override
    public List<GlobalBill> getGlobalBills(Date date1, Date date2) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class)
                .add(Restrictions.between("createdDate", date1, date2))
                .add(Restrictions.eq("closed", true));
        return crit.list();
    }

    @Override
    public List<GlobalBill> getGlobalBillsWithNullInsurance() {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class)
                .add(Restrictions.eq("insurance", null));
        return crit.list();
    }

    @Override
    public List<Consommation> getConsommationByGlobalBills(
            List<GlobalBill> globalBills) {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(Consommation.class);
        criteria.add(Restrictions.in("globalBill", globalBills));
        return criteria.list();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getAllSubmittedPaymentRefunds()
     */
    @Override
    public List<PaymentRefund> getAllSubmittedPaymentRefunds() {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(PaymentRefund.class);
        return criteria.list();
    }

    @Override
    public PaymentRefund getRefundById(Integer id) {
        return (PaymentRefund) sessionFactory.getCurrentSession().get(PaymentRefund.class, id);
    }

    @Override
    public PaidServiceBillRefund getPaidServiceBillRefund(
            Integer paidSviceBillRefundid) {
        return (PaidServiceBillRefund) sessionFactory.getCurrentSession().get(PaidServiceBillRefund.class,
                paidSviceBillRefundid);
    }

    @Override
    public List<PaymentRefund> getRefundsByBillPayment(BillPayment payment) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(PatientServiceBill.class);
        crit.add(Expression.eq("consommation", payment));
        crit.add(Restrictions.eq("voided", false));
        return crit.list();
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getRefundsBetweenDatesAndByCollector(java.util.Date, java
     * .util.Date, org.openmrs.User)
     */
    @Override
    public List<PaymentRefund> getRefundsBetweenDatesAndByCollector(
            Date startDate, Date endDate, User collector) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(PaymentRefund.class)
                .add(Restrictions.between("createdDate", startDate, endDate));
        if (collector != null)
            crit.add(Restrictions.eq("creator", collector));
        return crit.list();
    }

    @Override
    public InsurancePolicy getInsurancePolicyByThirdParty(ThirdParty t) {
        System.out.print(" am getting in getinsurancepolicybythird party in hibernate " + t.getThirdPartyId());


        InsurancePolicy insurancePolicy =
                (InsurancePolicy) sessionFactory.getCurrentSession().createCriteria(InsurancePolicy.class)
                        .add(Restrictions.eq("thirdParty", t)).list().get(0);
        //.uniqueResult();

        System.out.print(" insurancePolicyinsurancePolicyinsurancePolicyinsurancePolicy ");
        return insurancePolicy;
    }

    @Override
    public int getTotalConsommations(Date startDate, Date endDate, Insurance insurance, ThirdParty tp,
                                     User billCreator, Department department) {
        Session session = sessionFactory.getCurrentSession();

        StringBuilder combinedSearch = generateConsommationsQuery("SELECT count(*) FROM moh_bill_consommation c ",insurance, tp, billCreator, department);

        Query query = session.createSQLQuery(combinedSearch.toString())
                .setParameter("startDate", Utils.formatDateForQuery(startDate, true))
                .setParameter("endDate", Utils.formatDateForQuery(endDate, false));

        fillConsommationsQueryBaseParams(insurance, tp, billCreator, department, query);

        return Integer.parseInt(query.list().get(0).toString());
    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getConsommations(java.util.Date, java.util.Date, org.openmrs
     * .module.mohbilling.model.Insurance, org.openmrs.module.mohbilling.model.ThirdParty, org.openmrs.User)
     */
    @Override
    public List<Consommation> getConsommations(Date startDate,
                                               Date endDate, Insurance insurance, ThirdParty tp,
                                               User billCreator, Department department, int limit, int offSet) {
        if (startDate == null || endDate == null) {
            return new ArrayList<>();
        }

        Session session = sessionFactory.getCurrentSession();

        StringBuilder combinedSearch = generateConsommationsQuery("SELECT c.* FROM moh_bill_consommation c ",insurance, tp, billCreator, department);

        combinedSearch.append(" LIMIT :limit OFFSET :offSet");

        Query query = session.createSQLQuery(combinedSearch.toString())
                .addEntity("c", Consommation.class)
                .setParameter("startDate", Utils.formatDateForQuery(startDate, true))
                .setParameter("endDate", Utils.formatDateForQuery(endDate, false));

        fillConsommationsQueryBaseParams(insurance, tp, billCreator, department, query);

        // Setting limit to default if zero is provided to avoid performance degradation.
        query.setParameter("limit", limit <= 0 ? 100 : limit);
        query.setParameter("offSet", Math.max(offSet, 0));


        return query.list();
    }

    private static void fillConsommationsQueryBaseParams(Insurance insurance, ThirdParty tp, User billCreator,
                                                         Department department, Query query) {
        if (insurance != null) {
            query.setParameter("insuranceId", insurance.getInsuranceId());
        }
        if (tp != null) {
            query.setParameter("thirdPartyId", tp.getThirdPartyId());
        }
        if (billCreator != null) {
            query.setParameter("billCreatorId", billCreator.getUserId());
        }
        if (department != null) {
            query.setParameter("departmentId", department.getDepartmentId());
        }
    }

    private static StringBuilder generateConsommationsQuery(String baseQuery, Insurance insurance, ThirdParty tp, User billCreator,
                                                            Department department) {
        StringBuilder combinedSearch = new StringBuilder(baseQuery)
                .append("INNER JOIN moh_bill_patient_bill pb ON pb.patient_bill_id = c.patient_bill_id ")
                .append("AND c.created_date BETWEEN :startDate AND :endDate");

        if (insurance != null || tp != null) {
            combinedSearch
                    .append(" INNER JOIN moh_bill_beneficiary b ON b.beneficiary_id=c.beneficiary_id ")
                    .append(" INNER JOIN moh_bill_insurance_policy ip ON ip.insurance_policy_id=b.insurance_policy_id ")
                    .append(" INNER JOIN moh_bill_insurance i ON i.insurance_id = ip.insurance_id ");

            if (insurance != null)
                combinedSearch.append(" AND i.insurance_id = :insuranceId");

            if (tp != null)
                combinedSearch.append(" AND ip.third_party_id = :thirdPartyId");
        }

        if (billCreator != null)
            combinedSearch.append(" AND c.creator = :billCreatorId");

        if (department != null)
            combinedSearch.append(" AND c.department_id = :departmentId");
        return combinedSearch;
    }

    @Override
    public List<Consommation> getConsommationsWithPatientNotConfirmed(Date startDate,
                                                                      Date endDate) {
        Session session = sessionFactory.getCurrentSession();
        DateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch.append("SELECT c.* FROM moh_bill_consommation c "
                + " inner join moh_bill_patient_bill pb on pb.patient_bill_id=c.patient_bill_id and paymentConfirmed=0"
                + " and c.created_date between '" + df.format(startDate) + " 00:00:00 " + "' AND '" + df.format(endDate) + " 23:59:59'");

        List<Consommation> consommations = session
                .createSQLQuery(combinedSearch.toString())
                .addEntity("c", Consommation.class).list();

        return consommations;
    }

    @Override
    public List<Consommation> getDCPConsommations(Date startDate, Date endDate, User billCreator) {
        Session session = sessionFactory.getCurrentSession();
        DateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch.append("SELECT c.* FROM moh_bill_consommation c "
                //+" inner join moh_bill_patient_bill pb on pb.patient_bill_id=c.patient_bill_id"
                //+ " inner join moh_bill_beneficiary b on b.beneficiary_id=c.beneficiary_id "
                //+ " inner join moh_bill_insurance_policy ip on ip.insurance_policy_id=b.insurance_policy_id "
                //+ " inner join moh_bill_insurance i on i.insurance_id = ip.insurance_id "
                + " inner join moh_bill_patient_service_bill psb on c.consommation_id=psb.consommation_id "
                + " and psb.is_paid='1' and psb.item_type='2' and psb.voided='0' "
                + " and c.created_date between '" + df.format(startDate) + " 00:00:00 " + "' AND '" + df.format(endDate) + " 23:59:59'");
			/*if (insurance != null)
				combinedSearch.append(" and i.insurance_id ='"+insurance.getInsuranceId()+"'");
			if (tp != null)
				combinedSearch.append(" and ip.third_party_id ='"+tp.getThirdPartyId()+"'");*/

        if (billCreator != null)
            combinedSearch.append(" and c.creator ='" + billCreator.getUserId() + "'");
        combinedSearch.append(" GROUP BY c.consommation_id ");

		/*if (department != null)
			combinedSearch.append(" and c.department_id ='"+department.getDepartmentId()+"'");*/

        List<Consommation> consommations = session
                .createSQLQuery(combinedSearch.toString())
                .addEntity("c", Consommation.class).list();
        return consommations;
    }

    @Override
    public int applyInsurancePrices(Integer targetInsuranceId, Integer sourceInsuranceId) {
        String sql = "UPDATE moh_bill_billable_service t1 "
                + "INNER JOIN moh_bill_billable_service t2 "
                + "ON t1.facility_service_price_id = t2.facility_service_price_id "
                + "SET t1.maxima_to_pay = t2.maxima_to_pay "
                + "WHERE t1.insurance_id = :targetId "
                + "AND t2.insurance_id = :sourceId "
                + "AND t1.retired = 0 "
                + "AND t2.retired = 0";
        return sessionFactory.getCurrentSession()
                .createSQLQuery(sql)
                .setInteger("targetId", targetInsuranceId)
                .setInteger("sourceId", sourceInsuranceId)
                .executeUpdate();
    }

    @Override
    public void updateOtherInsurances(ServiceCategory sc) {
        Session session = sessionFactory.getCurrentSession();

        try {
            for (Insurance ins : InsuranceUtil.getAllInsurances()) {
                StringBuilder queryStr = new StringBuilder("");
                if (ins.getInsuranceId() != 1) {
                    ServiceCategory serviceCategory = getServiceCategoryByName(sc.getName(), ins);
                    if (serviceCategory == null) {
                        queryStr.append("insert ignore into moh_bill_service_category(name,description,created_date," +
                                "retired,insurance_id,creator)");
                        queryStr.append(" SELECT name,description,created_date,retired," + ins.getInsuranceId() + " " +
                                "as insurance_id,creator FROM moh_bill_service_category "
                                + " where service_category_id=" + sc.getServiceCategoryId() + ";");
                        session.createSQLQuery(queryStr.toString()).executeUpdate();
                    }

                }

            }
        } catch (Exception e) {
            // TODO: handle exception
        }

    }

    /* (non-Javadoc)
     * @see org.openmrs.module.mohbilling.db.BillingDAO#getTransactions(java.util.Date, java.util.Date, org.openmrs
     * .User, java.lang.String)
     */
    @Override
    public List<Transaction> getTransactions(Date startDate,
                                             Date endDate, User collector, String type) {
        Criteria crit = sessionFactory.getCurrentSession().createCriteria(Transaction.class)
                .add(Restrictions.between("createdDate", startDate, endDate));
        if (collector != null)
            crit.add(Restrictions.eq("collector", collector));
        if (type != null)
            crit.add(Restrictions.eq("reason", type));
        return crit.list();
    }

    @Override
    public GlobalBill getOpenGlobalBillByInsuranceCardNo(String insuranceCardNo) {
        try {
            Criteria crit = sessionFactory.getCurrentSession().createCriteria(GlobalBill.class, "globalBill");
            crit.add(Restrictions.eq("closed", false));
            crit.createAlias("globalBill.admission", "admission");
            crit.createAlias("admission.insurancePolicy", "insurancePolicy");
            crit.add(Restrictions.eq("insurancePolicy.insuranceCardNo", insuranceCardNo));
            List<GlobalBill> bills = crit.list();
            if (bills.size() == 1) {
                return bills.get(0);
            }
            if (bills.size() > 1) {
                log.warn("Found " + bills.size() + " GB(s) with insuranceCardNo " + insuranceCardNo + ", returning null");
            }
        } catch (Exception e) {
            log.error("Error getting open global bill", e);
        }
        return null;
    }

    @Override
    public List<InsurancePolicy> getAllInsurancePoliciesByPatient(Patient patient) throws DAOException {

        return sessionFactory
                .getCurrentSession()
                .createCriteria(InsurancePolicy.class)
                .add(Restrictions.eq("owner", patient)).list();
    }

    @Override
    public FacilityServicePrice getFacilityServiceByName(String name) {

        return (FacilityServicePrice) sessionFactory.getCurrentSession()
                .createCriteria(FacilityServicePrice.class)
                .add(Restrictions.eq("name", name)).add(Restrictions.eq("retired", false)).uniqueResult();
    }

    @Override
    public String getDiagnosisFromAdmissionToDischarge(String primaryAndSecondaryDiagnosis, Date startDate, Date endDate, Integer patientid) {
        List<Integer> conceptIds = getConceptIds(primaryAndSecondaryDiagnosis);
        if (conceptIds.isEmpty() || startDate == null || endDate == null || patientid == null) {
            return "";
        }

        String queryString = "select group_concat(cn.name order by o.obs_datetime separator ', ') as Diagnosis "
                + "from obs o "
                + "inner join concept_name cn on cn.concept_id = o.value_coded "
                + "where o.concept_id in (:conceptIds) "
                + "and o.obs_datetime >= :startDate "
                + "and o.obs_datetime <= :endDate "
                + "and o.person_id = :patientId "
                + "and o.voided = 0 "
                + "and cn.voided = 0 "
                + "group by o.person_id";

        Query query = sessionFactory.getCurrentSession().createSQLQuery(queryString);
        query.setParameterList("conceptIds", conceptIds);
        query.setTimestamp("startDate", startDate);
        query.setTimestamp("endDate", endDate);
        query.setInteger("patientId", patientid);

        List<String> diagnosis = query.list();
        if (diagnosis.size() == 0 || diagnosis.get(0) == null) {
            return "";
        }
        return diagnosis.get(0);
    }

    private List<Integer> getConceptIds(String conceptIds) {
        List<Integer> result = new ArrayList<Integer>();
        if (conceptIds == null) {
            return result;
        }
        for (String conceptId : conceptIds.split(",")) {
            try {
                result.add(Integer.valueOf(conceptId.trim()));
            } catch (NumberFormatException e) {
                log.warn("Ignoring invalid diagnosis concept id in global property: " + conceptId);
            }
        }
        return result;
    }

    @Override
    public List<PatientBillIrembo> getUnpaidBills(Patient patient) {
        if (patient == null || patient.getPatientId() == null) {
            return new ArrayList<PatientBillIrembo>();
        }
        Session session = sessionFactory.getCurrentSession();
        String sql = "SELECT pb.patient_bill_id FROM moh_bill_patient_bill as pb "
                + " INNER JOIN moh_bill_consommation cn ON pb.patient_bill_id = cn.patient_bill_id"
                + " INNER JOIN moh_bill_beneficiary b ON cn.beneficiary_id = b.beneficiary_id "
                + " WHERE b.patient_id = :patientId AND pb.paymentConfirmed=0 AND (pb.voided = 0 OR pb.voided IS NULL)"
                + " AND NOT EXISTS (SELECT 1 FROM moh_bill_payment bp WHERE bp.patient_bill_id = pb.patient_bill_id)"
                + " ORDER BY cn.created_date DESC";

        // log.error("The SQL Produces: " + sql);
        SQLQuery query = session.createSQLQuery(sql);
        query.setInteger("patientId", patient.getPatientId());
        List<?> ids = query.list();
        log.error(ids.size() + " bills are unpaid");
        List<PatientBillIrembo> bills = new ArrayList<PatientBillIrembo>();
        BigDecimal minimumPayment = BigDecimal.ZERO;
        String minimumPaymentGp = Context.getAdministrationService()
                .getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_IREMBO_MINIMUM_PAYMENT);
        if (minimumPaymentGp != null && !minimumPaymentGp.trim().isEmpty()) {
            try {
                minimumPayment = new BigDecimal(minimumPaymentGp.trim());
            } catch (NumberFormatException nfe) {
                log.warn("Invalid global property value for " + BillingConstants.GLOBAL_PROPERTY_IREMBO_MINIMUM_PAYMENT
                        + ": " + minimumPaymentGp + ". Defaulting to 0.");
            }
        }
        Integer attributeTypeId = null;
        PersonAttributeType phoneNumberType = null;
        if (GlobalPropertyConfig.isIremboAutoPhoneNumberEnabled()) {
            attributeTypeId = Integer.parseInt(Context.getAdministrationService()
                    .getGlobalProperty(BillingConstants.GLOBAL_PROPERTY_PHONENUMBER_PERSONAL_ATTRIBUTE));
            phoneNumberType = Context.getPersonService().getPersonAttributeType(attributeTypeId);
        }
        if (ids != null) {
            for (Object id : ids) {
                PatientBill patientBill = getPatientBill((Integer) id);
                if (patientBill == null) {
                    continue;
                }
                if (patientBill.getAmount() == null || patientBill.getAmount().compareTo(minimumPayment) < 0) {
                    continue;
                }

                PatientBillIrembo patientBillIrembo = new PatientBillIrembo();
                patientBillIrembo.setPatientBillId(patientBill.getPatientBillId());
                patientBillIrembo.setAmount(patientBill.getAmount());
                String batchNumber = patientBill.getBatchNumber();
                if (batchNumber != null && !batchNumber.trim().isEmpty()) {
                    patientBillIrembo.setInvoiceNumber(batchNumber.trim());
                } else {
                    patientBillIrembo.setInvoiceNumber(patientBill.getInvoiceNumber());
                }
                patientBillIrembo.setRetryCount(patientBill.getRetryCount());
                patientBillIrembo.setInitiatedAt(patientBill.getInitiatedAt());
                String paymentLinkUrl = patientBill.getPaymentLinkUrl();
                patientBillIrembo.setPaymentLinkUrl(
                        paymentLinkUrl != null && !paymentLinkUrl.trim().isEmpty() ? paymentLinkUrl.trim() : "");

                if (GlobalPropertyConfig.isIremboAutoPhoneNumberEnabled()) {
                    // Get the phone number from bill or person attribute when auto-load is enabled.
                    if (patientBill.getPhoneNumber() == null && patient.getPerson() != null && phoneNumberType != null) {
                        PersonAttribute attr = patient.getPerson().getAttribute(phoneNumberType);
                        if (attr != null) {
                            patientBillIrembo.setPhoneNumber(attr.getValue());
                        }
                    } else if (patientBill.getPhoneNumber() != null) {
                        patientBillIrembo.setPhoneNumber(patientBill.getPhoneNumber());
                    }
                } else {
                    patientBillIrembo.setPhoneNumber("");
                }

                Consommation consommation = getConsommationByPatientBill(patientBill);
                if (consommation != null && consommation.getDepartment() != null) {
                    patientBillIrembo.setDepartment(consommation.getDepartment().getName());
                }

                patientBillIrembo.setBillDate(patientBill.getCreatedDate());
                bills.add(patientBillIrembo);
            }
        }
        return bills;
    }

    @Override
    public List<PatientBill> getUnpaidBillsWithInvoiceNumber() {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(PatientBill.class);
        criteria.add(Restrictions.or(Restrictions.eq("isPaid", false),Restrictions.eq("paymentConfirmed", false)));
        criteria.add(Restrictions.or(Restrictions.eq("voided", false), Restrictions.isNull("voided")));
        criteria.add(Restrictions.isNotNull("invoiceNumber"));
        criteria.add(Restrictions.ne("invoiceNumber", ""));
        return criteria.list();
    }

    @Override
    public List<PatientBill> getUnpaidZeroDueBillsCreatedOnOrBefore(Date createdOnOrBefore) {
        return getUnpaidZeroDueBillsCreatedBetween(null, createdOnOrBefore);
    }

    @Override
    public List<PatientBill> getUnpaidZeroDueBillsCreatedBetween(Date createdOnOrAfter, Date createdOnOrBefore) {
        Criteria criteria = sessionFactory.getCurrentSession().createCriteria(PatientBill.class);
        criteria.add(Restrictions.or(Restrictions.eq("isPaid", false), Restrictions.eq("paymentConfirmed", false)));
        criteria.add(Restrictions.or(Restrictions.eq("voided", false), Restrictions.isNull("voided")));
        // Match decimal zero regardless of scale (0 vs 0.00).
        criteria.add(Restrictions.sqlRestriction("amount = 0"));
        criteria.add(Restrictions.isNotNull("createdDate"));
        if (createdOnOrAfter != null) {
            criteria.add(Restrictions.ge("createdDate", createdOnOrAfter));
        }
        if (createdOnOrBefore != null) {
            criteria.add(Restrictions.le("createdDate", createdOnOrBefore));
        }
        return criteria.list();
    }

    public PatientBill getPatientBillByInvoiceNumber(String invoiceNumber){
        return (PatientBill) sessionFactory.getCurrentSession()
        .createCriteria(PatientBill.class)
        .add(Restrictions.eq("invoiceNumber", invoiceNumber))
        .add(Restrictions.eq("isPaid", false))
        .uniqueResult();
    }

    public List<PatientServiceBill> getPatientServiceBillByConsomation(Integer consommationId){
        return sessionFactory.getCurrentSession()
        .createCriteria(PatientServiceBill.class)
        .add(Restrictions.eq("consommationId", consommationId))
        .list();
    }

    public PatientBill getPatientBillStatus(String invoiceNumber){
        List<PatientBill> results = sessionFactory.getCurrentSession()
        .createCriteria(PatientBill.class)
        .add(Restrictions.or(
            Restrictions.eq("invoiceNumber", invoiceNumber),
            Restrictions.eq("batchNumber", invoiceNumber)))
        .addOrder(Order.asc("patientBillId"))
        .setMaxResults(1)
        .list();
        return results.isEmpty() ? null : results.get(0);
    }

    @Override
    public PatientBill getPatientBillStatusForUpdate(String invoiceNumber) {
        return (PatientBill) sessionFactory.getCurrentSession()
                .createCriteria(PatientBill.class)
                .add(Restrictions.eq("invoiceNumber", invoiceNumber))
                .setLockMode(LockMode.UPGRADE)
                .uniqueResult();
    }

    @Override
    public List<PatientBill> getPatientBillsByBatchNumber(String batchNumber) {
        return sessionFactory.getCurrentSession()
                .createCriteria(PatientBill.class)
                .add(Restrictions.eq("batchNumber", batchNumber))
                .list();
    }

    @Override
    public List<Consommation> getConsommationsOld(Date startDate,
                                               Date endDate, Insurance insurance, ThirdParty tp,
                                               User billCreator, Department department) {
        Session session = sessionFactory.getCurrentSession();
        DateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        StringBuilder combinedSearch = new StringBuilder("");

        combinedSearch.append("SELECT c.* FROM moh_bill_consommation c "
                + " inner join moh_bill_patient_bill pb on pb.patient_bill_id=c.patient_bill_id"
                + " and c.created_date between '" + df.format(startDate) + " 00:00:00 " + "' AND '" + df.format(endDate) + " 23:59:59'");

        if (insurance != null || tp != null) {
            combinedSearch
                    .append(" inner join moh_bill_beneficiary b on b.beneficiary_id=c.beneficiary_id "
                            + " inner join moh_bill_insurance_policy ip on ip.insurance_policy_id=b.insurance_policy_id "
                            + " inner join moh_bill_insurance i on i.insurance_id = ip.insurance_id "
                    );

            if (insurance != null)
                combinedSearch.append(" and i.insurance_id ='" + insurance.getInsuranceId() + "'");

            if (tp != null)
                combinedSearch.append(" and ip.third_party_id ='" + tp.getThirdPartyId() + "'");
        }

        if (billCreator != null)
            combinedSearch.append(" and c.creator ='" + billCreator.getUserId() + "'");

        if (department != null)
            combinedSearch.append(" and c.department_id ='" + department.getDepartmentId() + "'");

        List<Consommation> consommations = session
                .createSQLQuery(combinedSearch.toString())
                .addEntity("c", Consommation.class).list();

        return consommations;
    }

	@Override
	public RhipIntegrationLog saveRhipIntegrationLog(RhipIntegrationLog logEntry) {
		sessionFactory.getCurrentSession().saveOrUpdate(logEntry);
		return logEntry;
	}

	@Override
	public List<RhipIntegrationLog> getRecentRhipIntegrationLogs(Integer limit) {
		int maxRows = (limit == null || limit <= 0) ? 200 : limit;
		return sessionFactory.getCurrentSession()
				.createCriteria(RhipIntegrationLog.class)
				.addOrder(Order.desc("dateCreated"))
				.setMaxResults(maxRows)
				.list();
	}

	@Override
	public List<RhipIntegrationLog> getRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria, Integer firstResult,
	                                                       Integer maxResults) {
		Criteria hibernateCriteria = buildRhipIntegrationLogCriteria(criteria);
		hibernateCriteria.addOrder(Order.desc("dateCreated"));
		hibernateCriteria.addOrder(Order.desc("rhipIntegrationLogId"));
		if (firstResult != null && firstResult > 0) {
			hibernateCriteria.setFirstResult(firstResult);
		}
		if (maxResults != null && maxResults > 0) {
			hibernateCriteria.setMaxResults(maxResults);
		}
		return hibernateCriteria.list();
	}

	@Override
	public Integer countRhipIntegrationLogs(RhipIntegrationLogSearchCriteria criteria) {
		Number count = (Number) buildRhipIntegrationLogCriteria(criteria)
				.setProjection(Projections.rowCount())
				.uniqueResult();
		return count == null ? 0 : count.intValue();
	}

	@Override
	public RhipVoucherItemRecord saveRhipVoucherItemRecord(RhipVoucherItemRecord record) {
		sessionFactory.getCurrentSession().saveOrUpdate(record);
		return record;
	}

	@Override
	public List<RhipVoucherItemRecord> getRhipVoucherItemRecordsByGlobalBill(GlobalBill globalBill) {
		if (globalBill == null) {
			return Collections.emptyList();
		}
		return sessionFactory.getCurrentSession()
				.createCriteria(RhipVoucherItemRecord.class)
				.add(Restrictions.eq("globalBill", globalBill))
				.addOrder(Order.desc("dateCreated"))
				.addOrder(Order.desc("rhipVoucherItemRecordId"))
				.list();
	}

	@Override
	public RhipVoucherItemRecord getLatestRhipVoucherItemRecord(PatientServiceBill patientServiceBill) {
		if (patientServiceBill == null) {
			return null;
		}
		return (RhipVoucherItemRecord) sessionFactory.getCurrentSession()
				.createCriteria(RhipVoucherItemRecord.class)
				.add(Restrictions.eq("patientServiceBill", patientServiceBill))
				.addOrder(Order.desc("dateCreated"))
				.addOrder(Order.desc("rhipVoucherItemRecordId"))
				.setMaxResults(1)
				.uniqueResult();
	}

	@Override
	public RhipVoucherSubmission saveRhipVoucherSubmission(RhipVoucherSubmission submission) {
		sessionFactory.getCurrentSession().saveOrUpdate(submission);
		return submission;
	}

	@Override
	public List<RhipVoucherSubmission> getRhipVoucherSubmissionsByGlobalBill(GlobalBill globalBill) {
		if (globalBill == null) {
			return Collections.emptyList();
		}
		return sessionFactory.getCurrentSession()
				.createCriteria(RhipVoucherSubmission.class)
				.add(Restrictions.eq("globalBill", globalBill))
				.addOrder(Order.desc("attemptNumber"))
				.addOrder(Order.desc("dateSubmitted"))
				.list();
	}

	@Override
	public RhipVoucherSubmission getLatestRhipVoucherSubmission(GlobalBill globalBill) {
		if (globalBill == null) {
			return null;
		}
		return (RhipVoucherSubmission) sessionFactory.getCurrentSession()
				.createCriteria(RhipVoucherSubmission.class)
				.add(Restrictions.eq("globalBill", globalBill))
				.addOrder(Order.desc("attemptNumber"))
				.addOrder(Order.desc("dateSubmitted"))
				.setMaxResults(1)
				.uniqueResult();
	}

	@Override
	public RhipVoucherSubmission getSuccessfulRhipVoucherSubmission(GlobalBill globalBill) {
		if (globalBill == null) {
			return null;
		}
		return (RhipVoucherSubmission) sessionFactory.getCurrentSession()
				.createCriteria(RhipVoucherSubmission.class)
				.add(Restrictions.eq("globalBill", globalBill))
				.add(Restrictions.eq("status", RhipVoucherSubmission.STATUS_SENT))
				.addOrder(Order.desc("attemptNumber"))
				.addOrder(Order.desc("dateSubmitted"))
				.setMaxResults(1)
				.uniqueResult();
	}

	@Override
	public List<GlobalBill> getRhipVoucherSubmissionGlobalBills(RhipVoucherSubmissionSearchCriteria criteria,
			Integer firstResult, Integer maxResults) {
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(buildRhipVoucherSubmissionSql(criteria, false));
		bindRhipVoucherSubmissionParameters(query, criteria);
		if (firstResult != null && firstResult > 0) {
			query.setFirstResult(firstResult);
		}
		if (maxResults != null && maxResults > 0) {
			query.setMaxResults(maxResults);
		}
		query.addEntity("gb", GlobalBill.class);
		return query.list();
	}

	@Override
	public Integer countRhipVoucherSubmissionGlobalBills(RhipVoucherSubmissionSearchCriteria criteria) {
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(buildRhipVoucherSubmissionSql(criteria, true));
		bindRhipVoucherSubmissionParameters(query, criteria);
		Object value = query.uniqueResult();
		if (value instanceof BigInteger) {
			return ((BigInteger) value).intValue();
		}
		if (value instanceof Number) {
			return ((Number) value).intValue();
		}
		return 0;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<Integer> getRhipVoucherSubmissionGlobalBillIds(RhipVoucherSubmissionSearchCriteria criteria) {
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(buildRhipVoucherSubmissionSql(criteria, false, true));
		bindRhipVoucherSubmissionParameters(query, criteria);
		List<Integer> ret = new ArrayList<Integer>();
		for (Object value : query.list()) {
			Object id = value instanceof Object[] ? ((Object[]) value)[0] : value;
			if (id instanceof Number) {
				ret.add(((Number) id).intValue());
			}
		}
		return ret;
	}

	private String buildRhipVoucherSubmissionSql(RhipVoucherSubmissionSearchCriteria criteria, boolean countOnly) {
		return buildRhipVoucherSubmissionSql(criteria, countOnly, false);
	}

	private String buildRhipVoucherSubmissionSql(RhipVoucherSubmissionSearchCriteria criteria, boolean countOnly,
			boolean idsOnly) {
		StringBuilder sql = new StringBuilder();
		if (countOnly) {
			sql.append("select count(distinct gb.global_bill_id) ");
		} else if (idsOnly) {
			sql.append("select distinct gb.global_bill_id ");
		} else {
			sql.append("select distinct {gb.*} ");
		}
		sql.append("from moh_bill_global_bill gb ");
		sql.append("join moh_bill_admission admission on gb.admission_id = admission.admission_id ");
		sql.append("join moh_bill_insurance_policy policy on admission.insurance_policy_id = policy.insurance_policy_id ");
		sql.append("join patient patient on policy.owner = patient.patient_id ");
		sql.append("left join person_name person_name on patient.patient_id = person_name.person_id and person_name.voided = 0 ");
		sql.append("left join patient_identifier patient_identifier on patient.patient_id = patient_identifier.patient_id and patient_identifier.voided = 0 ");
		sql.append("left join moh_bill_insurance insurance on gb.insurance_id = insurance.insurance_id ");
		sql.append("left join moh_bill_rhip_voucher_submission latest on latest.rhip_voucher_submission_id = ");
		sql.append("(select latest_inner.rhip_voucher_submission_id from moh_bill_rhip_voucher_submission latest_inner ");
		sql.append("where latest_inner.global_bill_id = gb.global_bill_id ");
		sql.append("order by latest_inner.attempt_number desc, latest_inner.date_submitted desc, latest_inner.rhip_voucher_submission_id desc limit 1) ");
		sql.append("where gb.closed = 1 ");
		sql.append("and (gb.voided = 0 or gb.voided is null) ");
		// The period is on the discharge date, or on the admission date as in the bill report
		sql.append(criteria != null && criteria.isAdmissionDateType() ? "and admission.admission_date " : "and gb.closing_date ");
		sql.append("between :dischargeStartDate and :dischargeEndDate ");
		String status = criteria == null ? null : criteria.getStatus();
		if (org.apache.commons.lang3.StringUtils.isNotBlank(status)
				&& !"ALL".equalsIgnoreCase(status.trim())) {
			sql.append("and ");
			sql.append(buildEffectiveSubmissionStatusSql());
			sql.append(" = :status ");
		}
		if (criteria != null && criteria.getInsuranceId() != null) {
			sql.append("and insurance.insurance_id = :insuranceId ");
		}
		else if (criteria != null && criteria.hasInsuranceIds()) {
			sql.append("and insurance.insurance_id in (:insuranceIds) ");
		}
		if (criteria != null && org.apache.commons.lang3.StringUtils.isNotBlank(criteria.getQuery())) {
			sql.append("and (lower(gb.bill_identifier) like :query ");
			sql.append("or lower(policy.insurance_card_no) like :query ");
			sql.append("or lower(patient_identifier.identifier) like :query ");
			sql.append("or lower(concat(coalesce(person_name.given_name, ''), ' ', coalesce(person_name.family_name, ''))) like :query) ");
		}
		if (!countOnly && !idsOnly) {
			sql.append("order by ").append(resolveRhipVoucherSubmissionSort(criteria)).append(" ")
					.append(resolveSortDirection(criteria)).append(", gb.global_bill_id desc");
		}
		return sql.toString();
	}

	private String buildEffectiveSubmissionStatusSql() {
		return "(case when ((gb.rhip_voucher_code is not null and gb.rhip_voucher_code <> '') "
				+ "or (gb.rhip_voucher_reference_number is not null and gb.rhip_voucher_reference_number <> '')) "
				+ "and exists (select 1 from moh_bill_rhip_voucher_submission confirmed_sub "
				+ "where confirmed_sub.global_bill_id = gb.global_bill_id and confirmed_sub.status = '"
				+ RhipVoucherSubmission.STATUS_CONFIRMED + "') "
				+ "then '" + RhipVoucherSubmission.STATUS_CONFIRMED + "' "
				+ "when (gb.rhip_voucher_code is not null and gb.rhip_voucher_code <> '') "
				+ "or (gb.rhip_voucher_reference_number is not null and gb.rhip_voucher_reference_number <> '') "
				+ "or exists (select 1 from moh_bill_rhip_voucher_submission sent_sub "
				+ "where sent_sub.global_bill_id = gb.global_bill_id and sent_sub.status = '"
				+ RhipVoucherSubmission.STATUS_SENT + "') "
				+ "then '" + RhipVoucherSubmission.STATUS_SENT + "' "
				+ "when latest.status is null then '" + RhipVoucherSubmission.STATUS_NOT_SENT + "' "
				+ "else latest.status end)";
	}

	private void bindRhipVoucherSubmissionParameters(SQLQuery query, RhipVoucherSubmissionSearchCriteria criteria) {
		query.setTimestamp("dischargeStartDate", criteria == null ? null : criteria.getDischargeStartDate());
		query.setTimestamp("dischargeEndDate", criteria == null ? null : criteria.getDischargeEndDate());
		String status = criteria == null ? null : criteria.getStatus();
		if (org.apache.commons.lang3.StringUtils.isNotBlank(status)
				&& !"ALL".equalsIgnoreCase(status.trim())) {
			query.setString("status", status.trim().toUpperCase());
		}
		if (criteria != null && criteria.getInsuranceId() != null) {
			query.setInteger("insuranceId", criteria.getInsuranceId());
		}
		else if (criteria != null && criteria.hasInsuranceIds()) {
			query.setParameterList("insuranceIds", criteria.getInsuranceIds());
		}
		if (criteria != null && org.apache.commons.lang3.StringUtils.isNotBlank(criteria.getQuery())) {
			query.setString("query", "%" + criteria.getQuery().trim().toLowerCase() + "%");
		}
	}

	private String resolveRhipVoucherSubmissionSort(RhipVoucherSubmissionSearchCriteria criteria) {
		String sort = criteria == null ? null : criteria.getSortBy();
		if ("patientName".equalsIgnoreCase(sort)) {
			return "person_name.given_name";
		}
		if ("globalBillNumber".equalsIgnoreCase(sort)) {
			return "gb.bill_identifier";
		}
		if ("totalAmount".equalsIgnoreCase(sort)) {
			return "gb.global_amount";
		}
		if ("status".equalsIgnoreCase(sort)) {
			return buildEffectiveSubmissionStatusSql();
		}
		return "gb.closing_date";
	}

	private String resolveSortDirection(RhipVoucherSubmissionSearchCriteria criteria) {
		String direction = criteria == null ? null : criteria.getSortDirection();
		return "asc".equalsIgnoreCase(direction) ? "asc" : "desc";
	}

	private Criteria buildRhipIntegrationLogCriteria(RhipIntegrationLogSearchCriteria searchCriteria) {
		Criteria criteria = sessionFactory.getCurrentSession().createCriteria(RhipIntegrationLog.class);
		if (searchCriteria == null) {
			return criteria;
		}
		if (searchCriteria.getStartDate() != null) {
			criteria.add(Restrictions.ge("dateCreated", searchCriteria.getStartDate()));
		}
		if (searchCriteria.getEndDate() != null) {
			criteria.add(Restrictions.le("dateCreated", searchCriteria.getEndDate()));
		}
		if (org.apache.commons.lang3.StringUtils.isNotBlank(searchCriteria.getSenderUsername())) {
			criteria.add(Restrictions.ilike("senderUsername", "%" + searchCriteria.getSenderUsername().trim() + "%"));
		}
		if (org.apache.commons.lang3.StringUtils.isNotBlank(searchCriteria.getOperationType())) {
			criteria.add(Restrictions.eq("operationType", searchCriteria.getOperationType().trim()));
		}
		if (org.apache.commons.lang3.StringUtils.isNotBlank(searchCriteria.getResponseStatus())) {
			criteria.add(Restrictions.eq("responseStatus", searchCriteria.getResponseStatus().trim()));
		}
		if (searchCriteria.getResponseCode() != null) {
			criteria.add(Restrictions.eq("responseCode", searchCriteria.getResponseCode()));
		}
		if (org.apache.commons.lang3.StringUtils.isNotBlank(searchCriteria.getQuery())) {
			String query = "%" + searchCriteria.getQuery().trim() + "%";
			criteria.add(Restrictions.or(
					Restrictions.ilike("endpointUrl", query),
					Restrictions.or(
							Restrictions.ilike("requestPayload", query),
							Restrictions.or(
									Restrictions.ilike("responseBody", query),
									Restrictions.ilike("errorMessage", query)))));
		}
		return criteria;
	}

	@Override
	public Proforma saveProforma(Proforma proforma) {
		sessionFactory.getCurrentSession().saveOrUpdate(proforma);
		return proforma;
	}

	@Override
	public Proforma getProforma(Integer proformaId) {
		return (Proforma) sessionFactory.getCurrentSession().get(Proforma.class, proformaId);
	}

	@Override
	public Proforma getProformaByUuid(String uuid) {
		return (Proforma) sessionFactory.getCurrentSession()
				.createCriteria(Proforma.class)
				.add(Restrictions.eq("uuid", uuid))
				.uniqueResult();
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<Proforma> getProformas(Patient patient, Insurance insurance, Date startDate, Date endDate,
			String status, String identifier, Integer maxResults) {
		Criteria criteria = sessionFactory.getCurrentSession().createCriteria(Proforma.class);
		if (patient != null) {
			criteria.add(Restrictions.eq("patient", patient));
		}
		if (insurance != null) {
			criteria.add(Restrictions.eq("insurance", insurance));
		}
		if (startDate != null) {
			criteria.add(Restrictions.ge("createdDate", startDate));
		}
		if (endDate != null) {
			criteria.add(Restrictions.lt("createdDate", endDate));
		}
		if (status != null) {
			criteria.add(Restrictions.eq("status", status));
		}
		if (identifier != null) {
			criteria.add(Restrictions.like("identifier", identifier, org.hibernate.criterion.MatchMode.ANYWHERE));
		}
		criteria.addOrder(Order.desc("createdDate"));
		if (maxResults != null) {
			criteria.setMaxResults(maxResults);
		}
		return criteria.list();
	}

	@Override
	public List<IremboHttpLog> listIremboHttpLogs(Date from, Date to, int limit) {
		return listIremboHttpLogs(from, to, limit, false);
	}

	@Override
	public List<IremboHttpLog> listIremboHttpLogs(Date from, Date to, int limit, boolean failedOnly) {
		if (from == null || to == null || limit <= 0) {
			return Collections.emptyList();
		}
		String sql = "SELECT irembo_http_log_id AS id, started_at AS started_at, duration_ms AS duration_ms, "
				+ "http_method AS http_method, url AS url, http_status AS http_status, "
				+ "error_message AS error_message "
				+ "FROM moh_bill_irembo_http_log "
				+ "WHERE started_at >= :fromDate AND started_at <= :toDate ";
		if (failedOnly) {
			sql += "AND (http_status IS NULL OR http_status < 200 OR http_status > 299) ";
		}
		sql += "ORDER BY started_at DESC, irembo_http_log_id DESC";
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(sql);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setTimestamp("fromDate", from);
		query.setTimestamp("toDate", to);
		query.setMaxResults(Math.min(limit, 100));
		return mapIremboLogs(query.list(), false);
	}

	@Override
	public List<IremboHttpLog> listIremboHttpLogsByStatus(Date from, Date to, Integer httpStatus, int limit) {
		if (from == null || to == null || limit <= 0) {
			return Collections.emptyList();
		}
		String sql = "SELECT irembo_http_log_id AS id, started_at AS started_at, duration_ms AS duration_ms, "
				+ "http_method AS http_method, url AS url, http_status AS http_status, "
				+ "error_message AS error_message "
				+ "FROM moh_bill_irembo_http_log "
				+ "WHERE started_at >= :fromDate AND started_at < :toDate ";
		if (httpStatus == null) {
			sql += "AND http_status IS NULL ";
		}
		else {
			sql += "AND http_status = :httpStatus ";
		}
		sql += "ORDER BY started_at DESC, irembo_http_log_id DESC";
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(sql);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setTimestamp("fromDate", from);
		query.setTimestamp("toDate", to);
		if (httpStatus != null) {
			query.setInteger("httpStatus", httpStatus);
		}
		query.setMaxResults(Math.min(limit, 100));
		return mapIremboLogs(query.list(), false);
	}

	@Override
	public List<IremboHttpStatusCount> countIremboHttpStatuses(Date from, Date to) {
		List<IremboHttpStatusCount> counts = new ArrayList<IremboHttpStatusCount>();
		if (from == null || to == null) {
			return counts;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT http_status AS http_status, COUNT(*) AS request_count "
						+ "FROM moh_bill_irembo_http_log "
						+ "WHERE started_at >= :fromDate AND started_at < :toDate "
						+ "GROUP BY http_status "
						+ "ORDER BY http_status");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setTimestamp("fromDate", from);
		query.setTimestamp("toDate", to);
		List<?> rows = query.list();
		if (rows == null) {
			return counts;
		}
		IremboHttpStatusCount noResponse = null;
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			Object status = mapValue(values, "http_status");
			IremboHttpStatusCount count = new IremboHttpStatusCount(
					status == null ? null : Integer.valueOf(intValue(status)),
					intValue(mapValue(values, "request_count")));
			if (count.getHttpStatus() == null) {
				noResponse = count;
			}
			else {
				counts.add(count);
			}
		}
		if (noResponse != null) {
			counts.add(noResponse);
		}
		return counts;
	}

	@Override
	public IremboHttpLog getIremboHttpLog(Long id) {
		if (id == null) {
			return null;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT irembo_http_log_id AS id, started_at AS started_at, duration_ms AS duration_ms, "
						+ "http_method AS http_method, url AS url, http_status AS http_status, "
						+ "request_body AS request_body, response_body AS response_body, "
						+ "error_message AS error_message "
						+ "FROM moh_bill_irembo_http_log WHERE irembo_http_log_id = :id");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setLong("id", id);
		List<IremboHttpLog> rows = mapIremboLogs(query.list(), true);
		return rows.isEmpty() ? null : rows.get(0);
	}

	@Override
	public List<IremboHttpMinute> listIremboHttpMinutes(Date from, Date to) {
		List<IremboHttpMinute> minutes = new ArrayList<IremboHttpMinute>();
		if (from == null || to == null) {
			return minutes;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT DATE_FORMAT(started_at, '%Y-%m-%d %H:%i') AS minute_key, "
						+ "COUNT(*) AS request_count, AVG(duration_ms) AS avg_duration_ms "
						+ "FROM moh_bill_irembo_http_log "
						+ "WHERE started_at >= :fromDate AND started_at <= :toDate "
						+ "GROUP BY DATE_FORMAT(started_at, '%Y-%m-%d %H:%i') "
						+ "ORDER BY minute_key");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setTimestamp("fromDate", from);
		query.setTimestamp("toDate", to);
		List<?> rows = query.list();
		if (rows == null) {
			return minutes;
		}
		SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			String key = values.get("minute_key") == null ? null : values.get("minute_key").toString();
			if (key == null) {
				continue;
			}
			try {
				int count = intValue(values.get("request_count"));
				Integer average = count <= 0 ? null : Integer.valueOf((int) Math.round(doubleValue(values.get("avg_duration_ms"))));
				minutes.add(new IremboHttpMinute(format.parse(key), count, average));
			}
			catch (ParseException ex) {
				log.warn("Skipping Irembo HTTP minute " + key, ex);
			}
		}
		return minutes;
	}

	@Override
	public List<IremboHttpStatusDay> listIremboHttpStatusDays() {
		List<IremboHttpStatusDay> days = new ArrayList<IremboHttpStatusDay>();
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT DATE_FORMAT(started_at, '%Y-%m-%d') AS day_key, http_status, COUNT(*) AS request_count "
						+ "FROM moh_bill_irembo_http_log "
						+ "GROUP BY DATE_FORMAT(started_at, '%Y-%m-%d'), http_status "
						+ "ORDER BY day_key, http_status");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<?> rows = query.list();
		if (rows == null) {
			return days;
		}
		SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			String key = values.get("day_key") == null ? null : values.get("day_key").toString();
			if (key == null) {
				continue;
			}
			Object status = values.get("http_status");
			try {
				days.add(new IremboHttpStatusDay(format.parse(key),
						status == null ? null : Integer.valueOf(intValue(status)),
						intValue(values.get("request_count"))));
			}
			catch (ParseException ex) {
				log.warn("Skipping Irembo HTTP status day " + key, ex);
			}
		}
		return days;
	}

	@Override
	public int purgeIremboHttpLogsBefore(Date cutoff, int batchSize) {
		if (cutoff == null || batchSize <= 0) {
			return 0;
		}
		int batch = Math.min(batchSize, 1000);
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"DELETE FROM moh_bill_irembo_http_log WHERE started_at < :cutoff "
						+ "ORDER BY started_at, irembo_http_log_id LIMIT " + batch);
		query.setTimestamp("cutoff", cutoff);
		return query.executeUpdate();
	}

	@Override
	public List<InsuranceReportGroup> getInsuranceReportGroups(boolean includeRetired) {
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT g.rc_insurance_group_id AS id, g.uuid AS uuid, g.name AS name, g.sort_weight AS sort_weight, "
						+ "g.voided AS voided FROM rc_insurance_group g "
						+ (includeRetired ? "" : "WHERE g.voided = 0 ")
						+ "ORDER BY g.voided, g.sort_weight, g.name, g.rc_insurance_group_id");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<?> rows = query.list();
		List<InsuranceReportGroup> groups = new ArrayList<InsuranceReportGroup>();
		Map<Integer, InsuranceReportGroup> byId = new HashMap<Integer, InsuranceReportGroup>();
		if (rows != null) {
			for (Object row : rows) {
				Map<?, ?> values = (Map<?, ?>) row;
				InsuranceReportGroup group = new InsuranceReportGroup();
				group.setId(intValue(values.get("id")));
				group.setUuid(text(values.get("uuid")));
				group.setName(text(values.get("name")));
				group.setSortWeight(intValue(values.get("sort_weight")));
				Object voided = values.get("voided");
				group.setVoided(voided instanceof Boolean ? (Boolean) voided : intValue(voided) != 0);
				groups.add(group);
				byId.put(group.getId(), group);
			}
		}
		if (byId.isEmpty()) {
			return groups;
		}
		SQLQuery members = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT rc_insurance_group_id, insurance_id FROM rc_insurance_group_member "
						+ "WHERE voided = 0 AND rc_insurance_group_id IN (:groupIds) ORDER BY insurance_id");
		members.setParameterList("groupIds", byId.keySet());
		List<?> memberRows = members.list();
		if (memberRows != null) {
			for (Object row : memberRows) {
				Object[] values = (Object[]) row;
				InsuranceReportGroup group = byId.get(intValue(values[0]));
				if (group != null) {
					group.getInsuranceIds().add(intValue(values[1]));
				}
			}
		}
		return groups;
	}

	@Override
	public InsuranceReportGroup getInsuranceReportGroup(Integer groupId) {
		if (groupId == null) {
			return null;
		}
		for (InsuranceReportGroup group : getInsuranceReportGroups(true)) {
			if (groupId.equals(group.getId())) {
				return group;
			}
		}
		return null;
	}

	@Override
	public Integer createInsuranceReportGroup(String name, int sortWeight, Integer creatorId) {
		String uuid = UUID.randomUUID().toString();
		SQLQuery insert = sessionFactory.getCurrentSession().createSQLQuery(
				"INSERT INTO rc_insurance_group (uuid, name, sort_weight, creator, date_created, voided) "
						+ "VALUES (:uuid, :name, :sortWeight, :creator, NOW(), 0)");
		insert.setString("uuid", uuid);
		insert.setString("name", name);
		insert.setInteger("sortWeight", sortWeight);
		insert.setInteger("creator", creatorId);
		insert.executeUpdate();
		SQLQuery id = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT rc_insurance_group_id FROM rc_insurance_group WHERE uuid = :uuid");
		id.setString("uuid", uuid);
		return intValue(id.uniqueResult());
	}

	@Override
	public void updateInsuranceReportGroup(Integer groupId, String name, int sortWeight, Integer changedById) {
		SQLQuery update = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE rc_insurance_group SET name = :name, sort_weight = :sortWeight, changed_by = :changedBy, "
						+ "date_changed = NOW() WHERE rc_insurance_group_id = :groupId");
		update.setString("name", name);
		update.setInteger("sortWeight", sortWeight);
		update.setInteger("changedBy", changedById);
		update.setInteger("groupId", groupId);
		update.executeUpdate();
	}

	@Override
	public void retireInsuranceReportGroup(Integer groupId, Integer userId, String reason) {
		SQLQuery members = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE rc_insurance_group_member SET voided = 1, voided_by = :userId, date_voided = NOW(), "
						+ "void_reason = :reason WHERE rc_insurance_group_id = :groupId AND voided = 0");
		members.setInteger("userId", userId);
		members.setString("reason", reason);
		members.setInteger("groupId", groupId);
		members.executeUpdate();
		SQLQuery group = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE rc_insurance_group SET voided = 1, voided_by = :userId, date_voided = NOW(), "
						+ "void_reason = :reason WHERE rc_insurance_group_id = :groupId AND voided = 0");
		group.setInteger("userId", userId);
		group.setString("reason", reason);
		group.setInteger("groupId", groupId);
		group.executeUpdate();
	}

	@Override
	public void setInsuranceReportGroupMembers(Integer groupId, Collection<Integer> insuranceIds, Integer userId) {
		Set<Integer> wanted = new LinkedHashSet<Integer>();
		if (insuranceIds != null) {
			for (Integer insuranceId : insuranceIds) {
				if (insuranceId != null) {
					wanted.add(insuranceId);
				}
			}
		}
		String dropRemoved = "UPDATE rc_insurance_group_member SET voided = 1, voided_by = :userId, "
				+ "date_voided = NOW(), void_reason = 'Removed from group' "
				+ "WHERE rc_insurance_group_id = :groupId AND voided = 0"
				+ (wanted.isEmpty() ? "" : " AND insurance_id NOT IN (:insuranceIds)");
		SQLQuery removed = sessionFactory.getCurrentSession().createSQLQuery(dropRemoved);
		removed.setInteger("userId", userId);
		removed.setInteger("groupId", groupId);
		if (!wanted.isEmpty()) {
			removed.setParameterList("insuranceIds", wanted);
		}
		removed.executeUpdate();
		if (wanted.isEmpty()) {
			return;
		}
		SQLQuery moved = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE rc_insurance_group_member SET voided = 1, voided_by = :userId, date_voided = NOW(), "
						+ "void_reason = 'Moved to another group' "
						+ "WHERE rc_insurance_group_id <> :groupId AND voided = 0 AND insurance_id IN (:insuranceIds)");
		moved.setInteger("userId", userId);
		moved.setInteger("groupId", groupId);
		moved.setParameterList("insuranceIds", wanted);
		moved.executeUpdate();
		SQLQuery existing = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT insurance_id FROM rc_insurance_group_member "
						+ "WHERE rc_insurance_group_id = :groupId AND voided = 0");
		existing.setInteger("groupId", groupId);
		Set<Integer> present = new HashSet<Integer>();
		for (Object value : existing.list()) {
			present.add(intValue(value));
		}
		for (Integer insuranceId : wanted) {
			if (present.contains(insuranceId)) {
				continue;
			}
			SQLQuery insert = sessionFactory.getCurrentSession().createSQLQuery(
					"INSERT INTO rc_insurance_group_member (uuid, rc_insurance_group_id, insurance_id, creator, "
							+ "date_created, voided) VALUES (:uuid, :groupId, :insuranceId, :creator, NOW(), 0)");
			insert.setString("uuid", UUID.randomUUID().toString());
			insert.setInteger("groupId", groupId);
			insert.setInteger("insuranceId", insuranceId);
			insert.setInteger("creator", userId);
			insert.executeUpdate();
		}
	}

	@Override
	public List<IremboHttpLog> listUnforwardedIremboHttpLogs(int limit, int maxAttempts) {
		if (limit <= 0 || maxAttempts <= 0) {
			return Collections.emptyList();
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT irembo_http_log_id AS id, started_at AS started_at, duration_ms AS duration_ms, "
						+ "http_method AS http_method, url AS url, http_status AS http_status, "
						+ "request_body AS request_body, response_body AS response_body, "
						+ "error_message AS error_message "
						+ "FROM moh_bill_irembo_http_log "
						+ "WHERE forwarded_at IS NULL AND forward_attempts < :maxAttempts "
						+ "ORDER BY irembo_http_log_id");
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setInteger("maxAttempts", maxAttempts);
		query.setMaxResults(Math.min(limit, 500));
		return mapIremboLogs(query.list(), true);
	}

	@Override
	public int countIremboHttpLogsOutOfAttempts(Collection<Long> ids, int maxAttempts) {
		if (ids == null || ids.isEmpty()) {
			return 0;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT COUNT(*) FROM moh_bill_irembo_http_log "
						+ "WHERE irembo_http_log_id IN (:ids) AND forwarded_at IS NULL AND forward_attempts >= :maxAttempts");
		query.setParameterList("ids", ids);
		query.setInteger("maxAttempts", maxAttempts);
		return intValue(query.uniqueResult());
	}

	@Override
	public int recordIremboHttpLogForwardFailure(Collection<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return 0;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE moh_bill_irembo_http_log SET forward_attempts = forward_attempts + 1 "
						+ "WHERE irembo_http_log_id IN (:ids) AND forwarded_at IS NULL");
		query.setParameterList("ids", ids);
		return query.executeUpdate();
	}

	@Override
	public int markIremboHttpLogsForwarded(Collection<Long> ids, Date forwardedAt) {
		if (ids == null || ids.isEmpty() || forwardedAt == null) {
			return 0;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"UPDATE moh_bill_irembo_http_log SET forwarded_at = :forwardedAt "
						+ "WHERE irembo_http_log_id IN (:ids) AND forwarded_at IS NULL");
		query.setTimestamp("forwardedAt", forwardedAt);
		query.setParameterList("ids", ids);
		return query.executeUpdate();
	}

	private static List<IremboHttpLog> mapIremboLogs(List<?> rows, boolean includeBodies) {
		List<IremboHttpLog> logs = new ArrayList<IremboHttpLog>();
		if (rows == null) {
			return logs;
		}
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			IremboHttpLog logRow = new IremboHttpLog();
			logRow.setId(longValue(values.get("id")));
			Object started = values.get("started_at");
			if (started instanceof Date) {
				logRow.setStartedAt((Date) started);
			}
			logRow.setDurationMs(intValue(values.get("duration_ms")));
			logRow.setHttpMethod(text(values.get("http_method")));
			logRow.setUrl(text(values.get("url")));
			Object status = values.get("http_status");
			logRow.setHttpStatus(status == null ? null : intValue(status));
			logRow.setErrorMessage(text(values.get("error_message")));
			if (includeBodies) {
				logRow.setRequestBody(text(values.get("request_body")));
				logRow.setResponseBody(text(values.get("response_body")));
			}
			logs.add(logRow);
		}
		return logs;
	}

	@Override
	public BuildReportDayCounts getBuildReportDayCounts(Date dayStart, Date dayEnd) {
		if (dayStart == null || dayEnd == null) {
			return new BuildReportDayCounts();
		}
		int admissions = countBuildReport(
				"SELECT COUNT(*) FROM moh_bill_admission "
						+ "WHERE voided = 0 AND admission_date >= :dayStart AND admission_date < :dayEnd",
				dayStart, dayEnd);
		int bills = countBuildReport(
				"SELECT COUNT(DISTINCT CASE "
						+ "WHEN global_bill_id IS NOT NULL THEN CAST(global_bill_id AS CHAR) "
						+ "WHEN voucher_id IS NOT NULL AND voucher_id <> '' THEN voucher_id "
						+ "ELSE CAST(admission_id AS CHAR) END) "
						+ "FROM moh_bill_bill_report_etl "
						+ "WHERE admission_date >= :dayStart AND admission_date < :dayEnd",
				dayStart, dayEnd);
		int reports = countBuildReport(
				"SELECT COUNT(DISTINCT global_bill_id) FROM moh_bill_insurance_report_etl "
						+ "WHERE admission_date >= :dayStart AND admission_date < :dayEnd "
						+ "AND global_bill_id IS NOT NULL",
				dayStart, dayEnd);
		return new BuildReportDayCounts(admissions, bills, reports);
	}

	@Override
	public List<BuildReportAdmission> listBuildReportAdmissions(Date dayStart, Date dayEnd) {
		List<BuildReportAdmission> admissions = new ArrayList<BuildReportAdmission>();
		if (dayStart == null || dayEnd == null) {
			return admissions;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT a.admission_id AS admission_id, "
						+ "TRIM(CONCAT_WS(' ', NULLIF(pn.given_name, ''), NULLIF(pn.middle_name, ''), "
						+ "NULLIF(pn.family_name, ''))) AS patient_name, "
						+ "gb.global_bill_id AS global_bill_id, gb.bill_identifier AS voucher_id, "
						+ "(SELECT COUNT(*) FROM moh_bill_bill_report_etl b WHERE b.admission_id = a.admission_id) AS bill_rows, "
						+ "(SELECT COUNT(*) FROM moh_bill_insurance_report_etl i "
						+ "WHERE gb.global_bill_id IS NOT NULL AND i.global_bill_id = gb.global_bill_id) AS insurance_rows "
						+ "FROM moh_bill_admission a "
						+ "LEFT JOIN moh_bill_insurance_policy ip ON ip.insurance_policy_id = a.insurance_policy_id "
						+ "LEFT JOIN person_name pn ON pn.person_name_id = ("
						+ "SELECT name.person_name_id FROM person_name name WHERE name.person_id = ip.owner "
						+ "AND COALESCE(name.voided, 0) = 0 ORDER BY name.preferred DESC, name.person_name_id DESC LIMIT 1) "
						+ "LEFT JOIN moh_bill_global_bill gb ON gb.admission_id = a.admission_id "
						+ "AND COALESCE(gb.voided, 0) = 0 "
						+ "WHERE a.voided = 0 AND a.admission_date >= :dayStart AND a.admission_date < :dayEnd "
						+ "ORDER BY a.admission_id");
		query.setTimestamp("dayStart", dayStart);
		query.setTimestamp("dayEnd", dayEnd);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<?> rows = query.list();
		if (rows == null) {
			return admissions;
		}
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			BuildReportAdmission admission = new BuildReportAdmission();
			admission.setAdmissionId(integerValue(values.get("admission_id")));
			admission.setPatientName(text(values.get("patient_name")));
			admission.setGlobalBillId(integerValue(values.get("global_bill_id")));
			admission.setVoucherId(text(values.get("voucher_id")));
			boolean hasBill = intValue(values.get("bill_rows")) > 0;
			boolean hasInsurance = intValue(values.get("insurance_rows")) > 0;
			admission.setHasBillEtl(hasBill);
			admission.setHasInsuranceEtl(hasInsurance);
			boolean unbuilt = !hasBill || (admission.getGlobalBillId() != null && !hasInsurance);
			admission.setUnbuilt(unbuilt);
			admissions.add(admission);
		}
		return admissions;
	}

	@Override
	public BuildReportAdmissionDetail getBuildReportAdmissionDetail(Integer admissionId) {
		BuildReportAdmissionDetail detail = new BuildReportAdmissionDetail();
		detail.setAdmissionId(admissionId);
		if (admissionId == null) {
			return detail;
		}
		SQLQuery header = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT a.admission_id AS admission_id, "
						+ "TRIM(CONCAT_WS(' ', NULLIF(pn.given_name, ''), NULLIF(pn.middle_name, ''), "
						+ "NULLIF(pn.family_name, ''))) AS patient_name, "
						+ "gb.global_bill_id AS global_bill_id, gb.bill_identifier AS voucher_id "
						+ "FROM moh_bill_admission a "
						+ "LEFT JOIN moh_bill_insurance_policy ip ON ip.insurance_policy_id = a.insurance_policy_id "
						+ "LEFT JOIN person_name pn ON pn.person_name_id = ("
						+ "SELECT name.person_name_id FROM person_name name WHERE name.person_id = ip.owner "
						+ "AND COALESCE(name.voided, 0) = 0 ORDER BY name.preferred DESC, name.person_name_id DESC LIMIT 1) "
						+ "LEFT JOIN moh_bill_global_bill gb ON gb.admission_id = a.admission_id "
						+ "AND COALESCE(gb.voided, 0) = 0 "
						+ "WHERE a.admission_id = :admissionId AND a.voided = 0");
		header.setInteger("admissionId", admissionId);
		header.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		Object headerRow = header.uniqueResult();
		if (headerRow instanceof Map) {
			Map<?, ?> values = (Map<?, ?>) headerRow;
			detail.setPatientName(text(values.get("patient_name")));
			detail.setGlobalBillId(integerValue(values.get("global_bill_id")));
			detail.setVoucherId(text(values.get("voucher_id")));
		}
		detail.setBillLines(listBuildReportBillLines(admissionId));
		if (detail.getGlobalBillId() != null) {
			detail.setInsuranceRows(listBuildReportInsuranceRows(detail.getGlobalBillId()));
		}
		return detail;
	}

	@Override
	public Integer getBuildReportGlobalBillId(Integer admissionId) {
		if (admissionId == null) {
			return null;
		}
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT gb.global_bill_id FROM moh_bill_global_bill gb "
						+ "INNER JOIN moh_bill_admission a ON a.admission_id = gb.admission_id "
						+ "WHERE a.admission_id = :admissionId AND a.voided = 0 AND COALESCE(gb.voided, 0) = 0");
		query.setInteger("admissionId", admissionId);
		return integerValue(query.uniqueResult());
	}

	private int countBuildReport(String sql, Date dayStart, Date dayEnd) {
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(sql);
		query.setTimestamp("dayStart", dayStart);
		query.setTimestamp("dayEnd", dayEnd);
		return intValue(query.uniqueResult());
	}

	private List<BuildReportBillLine> listBuildReportBillLines(Integer admissionId) {
		List<BuildReportBillLine> lines = new ArrayList<BuildReportBillLine>();
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT product_name, product_quantity, product_cost, total_invoice, co_payment, rssb_payment "
						+ "FROM moh_bill_bill_report_etl WHERE admission_id = :admissionId "
						+ "ORDER BY bill_report_etl_id");
		query.setInteger("admissionId", admissionId);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<?> rows = query.list();
		if (rows == null) {
			return lines;
		}
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			BuildReportBillLine line = new BuildReportBillLine();
			line.setProductName(text(values.get("product_name")));
			line.setQuantity(decimalValue(values.get("product_quantity")));
			line.setUnitCost(decimalValue(values.get("product_cost")));
			line.setTotalInvoice(decimalValue(values.get("total_invoice")));
			line.setCoPayment(decimalValue(values.get("co_payment")));
			line.setRssbPayment(decimalValue(values.get("rssb_payment")));
			lines.add(line);
		}
		return lines;
	}

	private List<BuildReportInsuranceRow> listBuildReportInsuranceRows(Integer globalBillId) {
		List<BuildReportInsuranceRow> rowsOut = new ArrayList<BuildReportInsuranceRow>();
		SQLQuery query = sessionFactory.getCurrentSession().createSQLQuery(
				"SELECT report_period_month, beneficiary_name, global_bill_identifier, "
						+ "total_100, total_patient, total_insurance "
						+ "FROM moh_bill_insurance_report_etl WHERE global_bill_id = :globalBillId "
						+ "ORDER BY report_period_month, insurance_report_etl_id");
		query.setInteger("globalBillId", globalBillId);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<?> rows = query.list();
		if (rows == null) {
			return rowsOut;
		}
		for (Object row : rows) {
			if (!(row instanceof Map)) {
				continue;
			}
			Map<?, ?> values = (Map<?, ?>) row;
			BuildReportInsuranceRow insuranceRow = new BuildReportInsuranceRow();
			Object period = values.get("report_period_month");
			insuranceRow.setReportPeriodMonth(period instanceof Date ? (Date) period : null);
			insuranceRow.setBeneficiaryName(text(values.get("beneficiary_name")));
			insuranceRow.setVoucherId(text(values.get("global_bill_identifier")));
			insuranceRow.setTotal100(decimalValue(values.get("total_100")));
			insuranceRow.setTotalPatient(decimalValue(values.get("total_patient")));
			insuranceRow.setTotalInsurance(decimalValue(values.get("total_insurance")));
			rowsOut.add(insuranceRow);
		}
		return rowsOut;
	}

	private static Integer integerValue(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof Number) {
			return Integer.valueOf(((Number) value).intValue());
		}
		String text = value.toString().trim();
		return text.length() == 0 ? null : Integer.valueOf(text);
	}

	private static BigDecimal decimalValue(Object value) {
		if (value == null) {
			return BigDecimal.ZERO;
		}
		if (value instanceof BigDecimal) {
			return (BigDecimal) value;
		}
		return new BigDecimal(value.toString());
	}

	private static String text(Object value) {
		return value == null ? null : value.toString();
	}

	private static int intValue(Object value) {
		if (value == null) {
			return 0;
		}
		if (value instanceof Number) {
			return ((Number) value).intValue();
		}
		return Integer.parseInt(value.toString());
	}

	private static long longValue(Object value) {
		if (value instanceof Number) {
			return ((Number) value).longValue();
		}
		return value == null ? 0L : Long.parseLong(value.toString());
	}

	private static double doubleValue(Object value) {
		if (value == null) {
			return 0d;
		}
		if (value instanceof Number) {
			return ((Number) value).doubleValue();
		}
		return Double.parseDouble(value.toString());
	}

	private static Object mapValue(Map<?, ?> values, String key) {
		if (values.containsKey(key)) {
			return values.get(key);
		}
		for (Map.Entry<?, ?> entry : values.entrySet()) {
			if (entry.getKey() != null && key.equalsIgnoreCase(entry.getKey().toString())) {
				return entry.getValue();
			}
		}
		return null;
	}
}
