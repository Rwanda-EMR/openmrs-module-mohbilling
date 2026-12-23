/**
 * 
 */
package org.openmrs.module.mohbilling.businesslogic;

import org.openmrs.Encounter;
import org.openmrs.Patient;
import org.openmrs.Visit;
import org.openmrs.api.APIException;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.InsurancePolicy;
import org.openmrs.module.mohbilling.service.BillingService;

import java.util.Date;
import java.util.List;

/**
 * @author emr
 *
 */
public class AdmissionUtil {

	public static final String NO_ACTIVE_VISIT_MESSAGE =
			"No active visit found for this patient. A bill cannot be opened until a visit is open.";

	/**
	 * Offers the BillingService to be use to talk to the DB
	 * 
	 * @return the BillingService
	 */
	private static BillingService getService() {

		return Context.getService(BillingService.class);
	}
	
	
	/**
	 * save the patient admission to DB
	 * @param admission patient admission to be saved
	 * @return the admission saved
	 */
	public static Admission savePatientAdmission(Admission admission){
		if (admission != null && admission.getAdmissionId() == null) {
			attachActiveVisitForNewAdmission(admission);
		}
		return getService().saveAdmission(admission);
	}

	/**
	 * A new admission, and the bill opened with it, must be linked to an active visit
	 * for the same patient. Existing admissions are left unchanged so older bills can
	 * still be updated.
	 */
	public static void attachActiveVisitForNewAdmission(Admission admission) {
		Patient patient = patientForAdmission(admission);
		Visit linked = admission.getVisit();
		if (linked != null) {
			if (!isActiveVisitForPatient(linked, patient)) {
				throw new APIException(NO_ACTIVE_VISIT_MESSAGE);
			}
			return;
		}
		admission.setVisit(requireActiveVisit(patient));
	}

	static Patient patientForAdmission(Admission admission) {
		if (admission == null || admission.getInsurancePolicy() == null) {
			return null;
		}
		return admission.getInsurancePolicy().getOwner();
	}

	/**
	 * When a bill/items move onto another GlobalBill, copy the source admission date onto the
	 * target admission so Bill Report (admission-month) stays with the original encounter period.
	 * Item created_date is left unchanged by callers. No-op when GBs are missing, identical, or
	 * the source date is null.
	 *
	 * @return true when the target admission date was updated and saved
	 */
	public static boolean alignTargetAdmissionDateToSource(GlobalBill sourceGlobalBill,
			GlobalBill targetGlobalBill) {
		if (sourceGlobalBill == null || targetGlobalBill == null
				|| sourceGlobalBill.getGlobalBillId() == null
				|| targetGlobalBill.getGlobalBillId() == null
				|| sourceGlobalBill.getGlobalBillId().equals(targetGlobalBill.getGlobalBillId())) {
			return false;
		}
		Admission sourceAdmission = sourceGlobalBill.getAdmission();
		Admission targetAdmission = targetGlobalBill.getAdmission();
		if (sourceAdmission == null || targetAdmission == null || sourceAdmission.getAdmissionDate() == null) {
			return false;
		}
		Date sourceDate = sourceAdmission.getAdmissionDate();
		Date targetDate = targetAdmission.getAdmissionDate();
		if (targetDate != null && targetDate.equals(sourceDate)) {
			return false;
		}
		targetAdmission.setAdmissionDate(sourceDate);
		savePatientAdmission(targetAdmission);
		return true;
	}

	public static List<Admission> getPatientAdmissionsByInsurancePolicy(InsurancePolicy ip){
		
		return getService().getAdmissionsListByInsurancePolicy(ip);
		
		
	}

	/**
	 * Resolves the OpenMRS visit to hard-link on a new admission.
	 * Prefers the encounter's visit only when that visit is still active; otherwise
	 * requires an active visit for the patient.
	 *
	 * @throws APIException when no active visit can be resolved
	 */
	public static Visit requireVisitForAdmission(Patient patient, Encounter encounter) {
		if (encounter != null && isActiveVisitForPatient(encounter.getVisit(), patient)) {
			return encounter.getVisit();
		}
		return requireActiveVisit(patient);
	}

	/**
	 * True when the visit is open, not voided, and belongs to the patient.
	 */
	public static boolean isActiveVisitForPatient(Visit visit, Patient patient) {
		if (visit == null || Boolean.TRUE.equals(visit.getVoided()) || visit.getStopDatetime() != null) {
			return false;
		}
		if (patient == null || patient.getPatientId() == null || visit.getPatient() == null
				|| visit.getPatient().getPatientId() == null) {
			return false;
		}
		return patient.getPatientId().equals(visit.getPatient().getPatientId());
	}

	/**
	 * A new global bill may be opened only when its admission is linked to an active visit.
	 *
	 * @throws APIException when the bill has no active visit
	 */
	public static void requireActiveVisitForNewBill(GlobalBill globalBill) {
		if (globalBill == null || globalBill.getGlobalBillId() != null) {
			return;
		}
		Admission admission = globalBill.getAdmission();
		Patient patient = patientForAdmission(admission);
		Visit visit = admission != null ? admission.getVisit() : null;
		if (!isActiveVisitForPatient(visit, patient)) {
			throw new APIException(NO_ACTIVE_VISIT_MESSAGE);
		}
	}

	/**
	 * Returns one active visit for the patient, or fails if none exist.
	 *
	 * @throws APIException when the patient has no active visit
	 */
	public static Visit requireActiveVisit(Patient patient) {
		if (patient == null) {
			throw new APIException(NO_ACTIVE_VISIT_MESSAGE);
		}
		List<Visit> activeVisits = Context.getVisitService().getActiveVisitsByPatient(patient);
		if (activeVisits == null || activeVisits.isEmpty()) {
			throw new APIException(NO_ACTIVE_VISIT_MESSAGE);
		}
		// Prefer the most recently started active visit when several are open
		Visit chosen = activeVisits.get(0);
		for (Visit candidate : activeVisits) {
			if (candidate == null || candidate.getStartDatetime() == null) {
				continue;
			}
			if (chosen.getStartDatetime() == null
					|| candidate.getStartDatetime().after(chosen.getStartDatetime())) {
				chosen = candidate;
			}
		}
		return chosen;
	}
	
}
