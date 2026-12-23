package org.openmrs.module.mohbilling.businesslogic;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One heavy report rebuild at a time. The dirty-queue drain, the nightly Bill and Insurance ETL
 * tasks, and the manual rematerialize task share this so they do not delete the same ETL rows
 * together. Cashiers are not blocked: only these background jobs take the gate.
 */
public final class ReportEtlGate {

	/** How long a nightly job waits for a single in-flight admission rebuild to finish. */
	public static final long NIGHTLY_WAIT_MS = 120_000L;

	private static final AtomicBoolean BUSY = new AtomicBoolean(false);
	private static volatile String owner = "";

	private ReportEtlGate() {
	}

	public static boolean tryAcquire(String ownerName, long waitMs) {
		long deadline = System.currentTimeMillis() + Math.max(0L, waitMs);
		while (true) {
			if (BUSY.compareAndSet(false, true)) {
				owner = ownerName == null ? "" : ownerName;
				return true;
			}
			if (System.currentTimeMillis() >= deadline) {
				return false;
			}
			try {
				Thread.sleep(200L);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return false;
			}
		}
	}

	public static void release() {
		owner = "";
		BUSY.set(false);
	}

	public static boolean isBusy() {
		return BUSY.get();
	}

	public static String getOwner() {
		return owner;
	}

	static void resetForTests() {
		BUSY.set(false);
		owner = "";
	}
}
