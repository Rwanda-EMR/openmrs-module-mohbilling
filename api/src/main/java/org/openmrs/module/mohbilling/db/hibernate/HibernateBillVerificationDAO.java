package org.openmrs.module.mohbilling.db.hibernate;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.openmrs.module.mohbilling.db.BillVerificationDAO;
import org.openmrs.module.mohbilling.model.BillItemVerification;
import org.openmrs.module.mohbilling.model.BillVerification;
import org.openmrs.module.mohbilling.model.BillVerificationEvent;
import org.openmrs.module.mohbilling.model.BillVerificationReason;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HibernateBillVerificationDAO implements BillVerificationDAO {

	private SessionFactory sessionFactory;

	public void setSessionFactory(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	private Session session() {
		return sessionFactory.getCurrentSession();
	}

	@Override
	public Map<Integer, BillVerification> getBillVerifications(Collection<Integer> globalBillIds) {
		Map<Integer, BillVerification> ret = new HashMap<Integer, BillVerification>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<BillVerification> found = session().createQuery("from BillVerification v where v.voided = false "
				+ "and v.globalBillId in (:ids)", BillVerification.class).setParameterList("ids", globalBillIds).list();
		for (BillVerification verification : found) {
			ret.put(verification.getGlobalBillId(), verification);
		}
		return ret;
	}

	@Override
	public BillVerification saveBillVerification(BillVerification verification) {
		session().saveOrUpdate(verification);
		return verification;
	}

	@Override
	public Map<Integer, BillItemVerification> getItems(Collection<Integer> globalBillIds) {
		Map<Integer, BillItemVerification> ret = new LinkedHashMap<Integer, BillItemVerification>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<BillItemVerification> found = session().createQuery("from BillItemVerification v left join fetch v.reason "
				+ "where v.voided = false and v.globalBillId in (:ids) order by v.patientServiceBillId", BillItemVerification.class)
				.setParameterList("ids", globalBillIds).list();
		for (BillItemVerification item : found) {
			ret.put(item.getPatientServiceBillId(), item);
		}
		return ret;
	}

	@Override
	public BillItemVerification saveItem(BillItemVerification item) {
		session().saveOrUpdate(item);
		return item;
	}

	@Override
	public Map<Integer, List<Integer>> getActiveItemIds(Collection<Integer> globalBillIds) {
		Map<Integer, List<Integer>> ret = new LinkedHashMap<Integer, List<Integer>>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<Object[]> rows = session().createQuery("select c.globalBill.globalBillId, psb.patientServiceBillId "
				+ "from PatientServiceBill psb join psb.consommation c "
				+ "where c.globalBill.globalBillId in (:ids) and (psb.voided is null or psb.voided = false) "
				+ "and (c.voided is null or c.voided = false) order by psb.patientServiceBillId", Object[].class)
				.setParameterList("ids", globalBillIds).list();
		for (Object[] row : rows) {
			Integer globalBillId = (Integer) row[0];
			List<Integer> itemIds = ret.get(globalBillId);
			if (itemIds == null) {
				itemIds = new ArrayList<Integer>();
				ret.put(globalBillId, itemIds);
			}
			itemIds.add((Integer) row[1]);
		}
		return ret;
	}

	@Override
	public Map<Integer, Object[]> getInsurances(Collection<Integer> globalBillIds) {
		Map<Integer, Object[]> ret = new HashMap<Integer, Object[]>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<Object[]> rows = session().createQuery("select gb.globalBillId, i.insuranceId, i.category "
				+ "from GlobalBill gb left join gb.insurance i where gb.globalBillId in (:ids)", Object[].class)
				.setParameterList("ids", globalBillIds).list();
		for (Object[] row : rows) {
			ret.put((Integer) row[0], new Object[] { row[1], row[2] });
		}
		return ret;
	}

	@Override
	public List<BillVerificationReason> getReasons(BillVerificationReason.Type type) {
		return session().createQuery("from BillVerificationReason r where r.type = :type and r.retired = false "
				+ "order by r.name", BillVerificationReason.class).setParameter("type", type).list();
	}

	@Override
	public BillVerificationReason getReason(Integer reasonId) {
		return reasonId == null ? null : session().get(BillVerificationReason.class, reasonId);
	}

	@Override
	public BillVerificationReason getReasonByName(BillVerificationReason.Type type, String name) {
		List<BillVerificationReason> found = session().createQuery("from BillVerificationReason r where r.type = :type "
				+ "and lower(r.name) = lower(:name)", BillVerificationReason.class)
				.setParameter("type", type).setParameter("name", name).setMaxResults(1).list();
		return found.isEmpty() ? null : found.get(0);
	}

	@Override
	public BillVerificationReason saveReason(BillVerificationReason reason) {
		session().saveOrUpdate(reason);
		return reason;
	}

	@Override
	public BillVerificationEvent saveEvent(BillVerificationEvent event) {
		session().save(event);
		return event;
	}

	@Override
	public List<BillVerificationEvent> getEvents(Integer globalBillId) {
		return session().createQuery("from BillVerificationEvent e left join fetch e.reason where e.voided = false "
				+ "and e.globalBillId = :globalBillId order by e.dateCreated, e.billVerificationEventId",
				BillVerificationEvent.class).setParameter("globalBillId", globalBillId).list();
	}

	@Override
	public Map<Integer, Integer> getEventCounts(Collection<Integer> globalBillIds) {
		Map<Integer, Integer> ret = new HashMap<Integer, Integer>();
		if (globalBillIds == null || globalBillIds.isEmpty()) {
			return ret;
		}
		List<Object[]> rows = session().createQuery("select e.globalBillId, count(e) from BillVerificationEvent e "
				+ "where e.voided = false and e.globalBillId in (:ids) group by e.globalBillId", Object[].class)
				.setParameterList("ids", globalBillIds).list();
		for (Object[] row : rows) {
			ret.put((Integer) row[0], ((Number) row[1]).intValue());
		}
		return ret;
	}
}
