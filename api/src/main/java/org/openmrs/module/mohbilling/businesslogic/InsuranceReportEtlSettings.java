package org.openmrs.module.mohbilling.businesslogic;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.api.AdministrationService;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Imaging/procedure service ids and the insurance ETL start floor. Loaded once per background
 * tick so a rebuild does not re-read those global properties for every line.
 */
public final class InsuranceReportEtlSettings {

	private final String imagingServiceIds;
	private final String procedureServiceIds;
	private final Date etlStartDate;

	public InsuranceReportEtlSettings(String imagingServiceIds, String procedureServiceIds, Date etlStartDate) {
		this.imagingServiceIds = imagingServiceIds == null ? "" : imagingServiceIds;
		this.procedureServiceIds = procedureServiceIds == null ? "" : procedureServiceIds;
		this.etlStartDate = etlStartDate == null ? new Date(0L) : etlStartDate;
	}

	public String getImagingServiceIds() {
		return imagingServiceIds;
	}

	public String getProcedureServiceIds() {
		return procedureServiceIds;
	}

	public Date getEtlStartDate() {
		return etlStartDate;
	}

	public static InsuranceReportEtlSettings load(AdministrationService admin) {
		String imaging = normalizeServiceIds(admin == null ? null : admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_IMAGING_SERVICES, "7,23"));
		String procedures = normalizeServiceIds(admin == null ? null : admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_PROCEDURE_SERVICES,
				"8,9,11,12,13,16,18,21"));
		String cfg = admin == null ? "" : admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_LOADED_SERVICE_CONFIGURATION, "");
		if (StringUtils.isNotBlank(cfg)) {
			String fromCfgImaging = tokenValue(cfg, "IMAGING=");
			String fromCfgProcedures = tokenValue(cfg, "PROCEDURES=");
			if (StringUtils.isNotBlank(fromCfgImaging)) {
				imaging = fromCfgImaging;
			}
			if (StringUtils.isNotBlank(fromCfgProcedures)) {
				procedures = fromCfgProcedures;
			}
		}
		String rawStart = admin == null ? null : admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_START_DATE,
				BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE);
		return new InsuranceReportEtlSettings(imaging, procedures, parseStartDate(rawStart));
	}

	static String normalizeServiceIds(String raw) {
		if (StringUtils.isBlank(raw)) {
			return "";
		}
		return raw.replace(" ", "");
	}

	static String tokenValue(String cfg, String token) {
		int idx = cfg.indexOf(token);
		if (idx < 0) {
			return null;
		}
		int start = idx + token.length();
		int end = cfg.indexOf(';', start);
		if (end < 0) {
			end = cfg.length();
		}
		return StringUtils.trimToNull(cfg.substring(start, end));
	}

	static Date parseStartDate(String raw) {
		if (StringUtils.isBlank(raw)) {
			raw = BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE;
		}
		try {
			return new SimpleDateFormat("yyyy-MM-dd").parse(raw.trim());
		} catch (ParseException e) {
			try {
				return new SimpleDateFormat("yyyy-MM-dd").parse(
						BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE);
			} catch (ParseException ignored) {
				return new Date(0L);
			}
		}
	}
}
