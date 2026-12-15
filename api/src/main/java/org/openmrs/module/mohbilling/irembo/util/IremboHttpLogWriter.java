package org.openmrs.module.mohbilling.irembo.util;

import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.hibernate.SQLQuery;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.type.StandardBasicTypes;

/**
 * Stores Irembo HTTP calls on one background thread so a cashier request never waits on the insert.
 */
public final class IremboHttpLogWriter {

	static final int QUEUE_CAPACITY = 200;
	static final int BODY_LIMIT = 16 * 1024;
	static final int URL_LIMIT = 500;
	static final int METHOD_LIMIT = 8;
	static final int ERROR_LIMIT = 1000;

	private static final Log log = LogFactory.getLog(IremboHttpLogWriter.class);
	private static final String INSERT = "INSERT INTO moh_bill_irembo_http_log "
			+ "(started_at, duration_ms, http_method, url, http_status, request_body, response_body, error_message) "
			+ "VALUES (:startedAt, :durationMs, :httpMethod, :url, :httpStatus, :requestBody, :responseBody, :errorMessage)";

	private static final BlockingQueue<IremboHttpCall> QUEUE = new LinkedBlockingQueue<IremboHttpCall>(QUEUE_CAPACITY);

	private static volatile SessionFactory sessionFactory;
	private static volatile boolean running;
	private static Thread thread;

	private IremboHttpLogWriter() {
	}

	public static void offer(Date startedAt, int durationMs, String httpMethod, String url, Integer httpStatus,
			String requestBody, String responseBody, String errorMessage) {
		IremboHttpCall call = new IremboHttpCall(startedAt == null ? new Date() : startedAt, Math.max(durationMs, 0),
				limit(httpMethod, METHOD_LIMIT), limit(url, URL_LIMIT), httpStatus, limit(requestBody, BODY_LIMIT),
				limit(responseBody, BODY_LIMIT), limit(errorMessage, ERROR_LIMIT));
		if (!QUEUE.offer(call)) {
			log.warn("Irembo HTTP log queue is full; dropped one call to " + call.getUrl());
		}
	}

	public static synchronized void start(SessionFactory factory) {
		if (factory == null) {
			log.warn("Irembo HTTP log writer was not started because the session factory is missing");
			return;
		}
		sessionFactory = factory;
		if (thread != null && thread.isAlive()) {
			return;
		}
		running = true;
		thread = new Thread(new Runnable() {
			@Override
			public void run() {
				drain();
			}
		}, "mohbilling-irembo-http-log");
		thread.setDaemon(true);
		thread.start();
	}

	public static synchronized void stop() {
		running = false;
		Thread current = thread;
		if (current != null) {
			current.interrupt();
			try {
				current.join(2000L);
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
			}
		}
	}

	static IremboHttpCall pollRecorded(long timeoutMillis) throws InterruptedException {
		return QUEUE.poll(timeoutMillis, TimeUnit.MILLISECONDS);
	}

	static void clearRecorded() {
		QUEUE.clear();
	}

	private static void drain() {
		while (running && !Thread.currentThread().isInterrupted()) {
			try {
				IremboHttpCall call = QUEUE.poll(1, TimeUnit.SECONDS);
				if (call != null) {
					insert(call);
				}
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}

	private static void insert(IremboHttpCall call) {
		SessionFactory factory = sessionFactory;
		if (factory == null) {
			log.warn("Irembo HTTP log insert skipped because the session factory is missing");
			return;
		}
		Session session = null;
		Transaction transaction = null;
		try {
			session = factory.openSession();
			transaction = session.beginTransaction();
			SQLQuery query = session.createSQLQuery(INSERT);
			query.setParameter("startedAt", call.getStartedAt(), StandardBasicTypes.TIMESTAMP);
			query.setParameter("durationMs", call.getDurationMs(), StandardBasicTypes.INTEGER);
			query.setParameter("httpMethod", call.getHttpMethod(), StandardBasicTypes.STRING);
			query.setParameter("url", call.getUrl(), StandardBasicTypes.STRING);
			query.setParameter("httpStatus", call.getHttpStatus(), StandardBasicTypes.INTEGER);
			query.setParameter("requestBody", call.getRequestBody(), StandardBasicTypes.STRING);
			query.setParameter("responseBody", call.getResponseBody(), StandardBasicTypes.STRING);
			query.setParameter("errorMessage", call.getErrorMessage(), StandardBasicTypes.STRING);
			query.executeUpdate();
			transaction.commit();
		}
		catch (RuntimeException ex) {
			if (transaction != null) {
				try {
					transaction.rollback();
				}
				catch (RuntimeException rollbackFailure) {
					log.warn("Irembo HTTP log rollback failed", rollbackFailure);
				}
			}
			log.warn("Irembo HTTP log insert failed for " + call.getUrl(), ex);
		}
		finally {
			if (session != null) {
				session.close();
			}
		}
	}

	static String limit(String value, int max) {
		if (value == null) {
			return null;
		}
		if (value.length() <= max) {
			return value;
		}
		return value.substring(0, max);
	}
}
