package org.openmrs.module.mohbilling.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A Recovery-owned set of insurers shown as one Bill Report / Insurance Report filter option
 * ({@code rc_insurance_group}). Members are the active rows of {@code rc_insurance_group_member}.
 */
public class InsuranceReportGroup {

	private Integer id;
	private String uuid;
	private String name;
	private int sortWeight;
	private boolean voided;
	private List<Integer> insuranceIds = new ArrayList<Integer>();

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getUuid() {
		return uuid;
	}

	public void setUuid(String uuid) {
		this.uuid = uuid;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public int getSortWeight() {
		return sortWeight;
	}

	public void setSortWeight(int sortWeight) {
		this.sortWeight = sortWeight;
	}

	public boolean isVoided() {
		return voided;
	}

	public void setVoided(boolean voided) {
		this.voided = voided;
	}

	public List<Integer> getInsuranceIds() {
		return insuranceIds;
	}

	public void setInsuranceIds(List<Integer> insuranceIds) {
		this.insuranceIds = insuranceIds == null ? new ArrayList<Integer>() : insuranceIds;
	}
}
