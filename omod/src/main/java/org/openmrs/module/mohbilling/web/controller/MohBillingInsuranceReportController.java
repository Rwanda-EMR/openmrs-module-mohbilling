package org.openmrs.module.mohbilling.web.controller;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.module.mohbilling.businesslogic.BillReportUtil;
import org.openmrs.module.mohbilling.businesslogic.BillReportUtil.InsuranceFilter;
import org.openmrs.module.mohbilling.businesslogic.FileExporter;
import org.openmrs.module.mohbilling.businesslogic.InsuranceUtil;
import org.openmrs.module.mohbilling.businesslogic.ReportsUtil;
import org.openmrs.module.mohbilling.model.HopService;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceRate;
import org.openmrs.module.mohbilling.model.InsuranceReport;
import org.openmrs.module.mohbilling.model.InsuranceReportItem;
import org.openmrs.web.WebConstants;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.ParameterizableViewController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class MohBillingInsuranceReportController extends
        ParameterizableViewController {
    protected final Log log = LogFactory.getLog(getClass());

    private void handleExportRequest(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        List<InsuranceReportItem> insuranceReportRecords = (List<InsuranceReportItem>) request.getSession().getAttribute("listOfAllServicesRevenue");
        Insurance insurance = (Insurance) request.getSession().getAttribute("insurance");

        if (insuranceReportRecords != null) {
            FileExporter.exportData(response, insurance, insuranceReportRecords);
        } else {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing export data.");
        }
    }

    /* (non-Javadoc)
     * @see org.springframework.web.servlet.mvc.ParameterizableViewController#handleRequestInternal(javax.servlet.http.HttpServletRequest, javax.servlet.http.HttpServletResponse)
     */
    @Override
    protected ModelAndView handleRequestInternal(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (Boolean.parseBoolean(request.getParameter("export"))) {
            log.info("Exporting insurance report XLSX file...");
            handleExportRequest(request, response);
            log.info("Done exporting!");
            return null; //avoid further processing
        }

        ModelAndView mav = new ModelAndView();
        mav.setViewName(getViewName());
        // Same combined MUTUELLE/RSSB dropdown as Bill Report.
        mav.addObject("insuranceOptions", BillReportUtil.buildInsuranceFilterOptions());
        mav.addObject("insurances", InsuranceUtil.getAllInsurances());

        if (request.getParameter("formStatus") != null
                && !request.getParameter("formStatus").equals("")) {

            List<InsuranceReportItem> insuranceReportRecords = new ArrayList<>();
            List<String> columns = new ArrayList<>();
            List<BigDecimal> totals = new ArrayList<BigDecimal>();

            BigDecimal total100 = BigDecimal.ZERO;
            BigDecimal insuranceFlatFee = BigDecimal.ZERO;

            String insuranceFilterStr = request.getParameter("insuranceFilter");
            if (insuranceFilterStr == null || insuranceFilterStr.trim().isEmpty()) {
                // Backward compatibility with older form field name / plain numeric id.
                insuranceFilterStr = request.getParameter("insuranceId");
            }
            InsuranceFilter insuranceFilter = BillReportUtil.resolveInsuranceFilter(insuranceFilterStr);
            Integer insuranceId = insuranceFilter.getInsurance() != null
                    ? insuranceFilter.getInsurance().getInsuranceId() : null;
            Integer insuranceGroupId = insuranceFilter.getGroupId();

            Insurance insurance = insuranceFilter.getInsurance();
            if (insurance == null && insuranceGroupId != null) {
                // Synthetic label for Excel/header when downloading a whole insurance group.
                insurance = new Insurance();
                insurance.setName(insuranceFilter.getGroupName());
            }
            InsuranceRate insuranceRate = insuranceFilter.getInsurance() != null
                    ? insuranceFilter.getInsurance().getCurrentRate() : null;
            request.getSession().setAttribute("insurance", insurance);
            mav.addObject("selectedInsuranceFilter", BillReportUtil.normalizeInsuranceFilterValue(insuranceFilterStr));
            mav.addObject("selectedInsuranceId", insuranceId);

            String startDateStr = request.getParameter("startDate");
            String endDateStr = request.getParameter("endDate");

            Date startDate = null;
            Date endDate = null;

            if ((startDateStr != null && !startDateStr.trim().isEmpty()) &&
                    (endDateStr != null && !endDateStr.trim().isEmpty())) {

                DateFormat formatter;
                try {
                    formatter = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                    startDate = formatter.parse(startDateStr + " 00:00:00");
                    endDate = formatter.parse(endDateStr + " 23:59:59");
                } catch (ParseException | IllegalArgumentException | NullPointerException ex) {
                    System.err.println("Date parse Exception: " + ex.getMessage());
                } finally {
                    formatter = null;
                }
            }

            try {

                if (startDate != null && endDate != null) {

                    InsuranceReport reportItems = ReportsUtil.getPatientServiceBillReport(insuranceId,
                            insuranceGroupId, startDate, endDate);
                    insuranceReportRecords = reportItems.getReportItems();

                    for (Map.Entry<String, BigDecimal> revenueItem : reportItems.getServiceTotalRevenues().entrySet()) {
                        columns.add(revenueItem.getKey());
                        totals.add(revenueItem.getValue());
                    }
                }

            } catch (Exception e) {
                request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
                        "No patient bill found Or Service categories not set properly. Contact System Admin... !");
                System.out.println("Error occurred generating Report: " + e.getMessage());
                e.printStackTrace();
                log.info(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>> " + e.getMessage());
            }

            if (insuranceRate != null && insuranceRate.getFlatFee() != null
                    && !Objects.equals(insuranceRate.getFlatFee(), BigDecimal.ZERO)) {
                insuranceFlatFee = insuranceRate.getFlatFee();
            }

            request.getSession().setAttribute("columns", columns);
            request.getSession().setAttribute("listOfAllServicesRevenue", insuranceReportRecords);

            mav.addObject("columns", columns);
            mav.addObject("totals", totals);
            mav.addObject("listOfAllServicesRevenue", insuranceReportRecords);
            String insuranceLabel = insurance != null && insurance.getName() != null
                    ? insurance.getName() : "All Insurances";
            mav.addObject("resultMsg", "[" + insuranceLabel + "] " +
                    "Bill from " + convertDate(startDate) + " To " + convertDate(endDate));
            mav.addObject("insuranceFlatFee", insuranceFlatFee);

            mav.addObject("insuranceRate", insuranceRate != null ? insuranceRate.getRate() : BigDecimal.ZERO);
            mav.addObject("total100", total100);
        }
        return mav;
    }

    private List<String> getColumns(List<HopService> reportColumns) {

        List<String> columns = reportColumns.stream()
                .map(HopService::getName)
                .distinct()
                .collect(Collectors.toList());

        if (!columns.contains("IMAGING")) {
            columns.add("IMAGING");
        }
        if (!columns.contains("PROCEDURES")) {
            columns.add("PROCED.");
        }
        return columns;
    }

    private String convertDate(Date date) {
        DateFormat dateFormat;
        try {
            dateFormat = new SimpleDateFormat("dd/MM/yyyy");
            return dateFormat.format(date);
        } catch (Exception ex) {
            System.err.println("Date parse Exception: " + ex.getMessage());
        } finally {
            dateFormat = null;
        }
        return "--";
    }
}
