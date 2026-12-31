package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.Patient;
import org.openmrs.Visit;
import org.openmrs.api.APIException;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.InsurancePolicy;

import java.util.Date;

/**
 * A new bill may open only when the admission is linked to the patient's active visit.
 */
public class AdmissionUtilActiveVisitTest {

	@Test
	public void activeVisitForSamePatientIsAccepted() {
		Patient patient = patient(10);
		Assert.assertTrue(AdmissionUtil.isActiveVisitForPatient(activeVisit(patient), patient));
	}

	@Test
	public void stoppedVisitIsRejected() {
		Patient patient = patient(10);
		Visit visit = activeVisit(patient);
		visit.setStopDatetime(new Date());
		Assert.assertFalse(AdmissionUtil.isActiveVisitForPatient(visit, patient));
	}

	@Test
	public void voidedVisitIsRejected() {
		Patient patient = patient(10);
		Visit visit = activeVisit(patient);
		visit.setVoided(Boolean.TRUE);
		Assert.assertFalse(AdmissionUtil.isActiveVisitForPatient(visit, patient));
	}

	@Test
	public void visitForAnotherPatientIsRejected() {
		Visit visit = activeVisit(patient(10));
		Assert.assertFalse(AdmissionUtil.isActiveVisitForPatient(visit, patient(11)));
	}

	@Test
	public void newBillWithoutVisitIsRejected() {
		GlobalBill bill = newBill(patient(10), null);
		try {
			AdmissionUtil.requireActiveVisitForNewBill(bill);
			Assert.fail("Expected bill open to be refused");
		}
		catch (APIException e) {
			Assert.assertEquals(AdmissionUtil.NO_ACTIVE_VISIT_MESSAGE, e.getMessage());
		}
	}

	@Test
	public void newBillWithStoppedVisitIsRejected() {
		Patient patient = patient(10);
		Visit visit = activeVisit(patient);
		visit.setStopDatetime(new Date());
		try {
			AdmissionUtil.requireActiveVisitForNewBill(newBill(patient, visit));
			Assert.fail("Expected bill open to be refused");
		}
		catch (APIException e) {
			Assert.assertEquals(AdmissionUtil.NO_ACTIVE_VISIT_MESSAGE, e.getMessage());
		}
	}

	@Test
	public void newBillWithActiveVisitIsAccepted() {
		Patient patient = patient(10);
		AdmissionUtil.requireActiveVisitForNewBill(newBill(patient, activeVisit(patient)));
	}

	@Test
	public void existingBillWithoutVisitCanStillBeSaved() {
		GlobalBill bill = newBill(patient(10), null);
		bill.setGlobalBillId(44);
		AdmissionUtil.requireActiveVisitForNewBill(bill);
	}

	@Test
	public void newAdmissionKeepsAnAlreadyLinkedActiveVisit() {
		Patient patient = patient(10);
		Visit visit = activeVisit(patient);
		Admission admission = admission(patient, visit);
		AdmissionUtil.attachActiveVisitForNewAdmission(admission);
		Assert.assertSame(visit, admission.getVisit());
	}

	@Test
	public void newAdmissionWithStoppedVisitIsRejected() {
		Patient patient = patient(10);
		Visit visit = activeVisit(patient);
		visit.setStopDatetime(new Date());
		try {
			AdmissionUtil.attachActiveVisitForNewAdmission(admission(patient, visit));
			Assert.fail("Expected admission to be refused");
		}
		catch (APIException e) {
			Assert.assertEquals(AdmissionUtil.NO_ACTIVE_VISIT_MESSAGE, e.getMessage());
		}
	}

	private static GlobalBill newBill(Patient patient, Visit visit) {
		GlobalBill bill = new GlobalBill();
		bill.setAdmission(admission(patient, visit));
		return bill;
	}

	private static Admission admission(Patient patient, Visit visit) {
		InsurancePolicy policy = new InsurancePolicy();
		policy.setOwner(patient);
		Admission admission = new Admission();
		admission.setInsurancePolicy(policy);
		admission.setVisit(visit);
		return admission;
	}

	private static Patient patient(int id) {
		Patient patient = new Patient();
		patient.setPatientId(id);
		return patient;
	}

	private static Visit activeVisit(Patient patient) {
		Visit visit = new Visit();
		visit.setPatient(patient);
		visit.setStartDatetime(new Date());
		visit.setVoided(Boolean.FALSE);
		return visit;
	}
}
