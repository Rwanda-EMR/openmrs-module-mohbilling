package org.openmrs.module.mohbilling.model;

/**
 * One queued Bill/Insurance report refresh. {@code generation} changes on every re-queue so a
 * rebuild that started from an older save does not clear a newer request.
 */
public class ReportEtlDirtyMark {

	private final int admissionId;
	private final int globalBillId;
	private final long generation;
	private final int attempts;

	public ReportEtlDirtyMark(int admissionId, int globalBillId, long generation, int attempts) {
		this.admissionId = admissionId;
		this.globalBillId = globalBillId;
		this.generation = generation;
		this.attempts = attempts;
	}

	public int getAdmissionId() {
		return admissionId;
	}

	public int getGlobalBillId() {
		return globalBillId;
	}

	public long getGeneration() {
		return generation;
	}

	public int getAttempts() {
		return attempts;
	}
}
