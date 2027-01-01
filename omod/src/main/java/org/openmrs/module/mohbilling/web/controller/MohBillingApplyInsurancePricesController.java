package org.openmrs.module.mohbilling.web.controller;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.InsuranceUtil;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.web.WebConstants;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.ParameterizableViewController;
import org.springframework.web.servlet.view.RedirectView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

/**
 * Copies billable-service prices from one insurance to another insurance in the
 * same category.
 */
public class MohBillingApplyInsurancePricesController extends ParameterizableViewController {

	protected final Log log = LogFactory.getLog(getClass());

	@Override
	protected ModelAndView handleRequestInternal(HttpServletRequest request, HttpServletResponse response)
			throws Exception {

		if (!Context.isAuthenticated()) {
			return new ModelAndView(new RedirectView(request.getContextPath() + "/login.htm"));
		}

		BillingService billingService = Context.getService(BillingService.class);
		Integer targetInsuranceId = parseId(request.getParameter("insuranceId"));
		if (targetInsuranceId == null) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR, "Select an insurance first.");
			return new ModelAndView(new RedirectView("insurance.list"));
		}

		Insurance target = billingService.getInsurance(targetInsuranceId);
		if (target == null || Boolean.TRUE.equals(target.isVoided())) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"The insurance with ID ['" + targetInsuranceId + "'] cannot be found !");
			return new ModelAndView(new RedirectView("insurance.list"));
		}

		if (request.getParameter("apply") != null) {
			return applyPrices(request, billingService, target);
		}

		ModelAndView mav = new ModelAndView(getViewName());
		mav.addObject("insurance", target);
		mav.addObject("sourceInsurances", sameCategoryInsurances(target));
		return mav;
	}

	private ModelAndView applyPrices(HttpServletRequest request, BillingService billingService, Insurance target) {
		Integer sourceInsuranceId = parseId(request.getParameter("sourceInsuranceId"));
		if (sourceInsuranceId == null) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Select the insurance whose prices should be copied.");
			return new ModelAndView(new RedirectView("applyInsurancePrices.form?insuranceId=" + target.getInsuranceId()));
		}

		Insurance source = billingService.getInsurance(sourceInsuranceId);
		if (source == null || Boolean.TRUE.equals(source.isVoided())) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR, "The source insurance cannot be found.");
			return new ModelAndView(new RedirectView("applyInsurancePrices.form?insuranceId=" + target.getInsuranceId()));
		}

		if (source.getInsuranceId().equals(target.getInsuranceId())) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Choose a different insurance as the price source.");
			return new ModelAndView(new RedirectView("applyInsurancePrices.form?insuranceId=" + target.getInsuranceId()));
		}

		if (!sameCategory(target, source)) {
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"Prices can only be copied from an insurance in the same category.");
			return new ModelAndView(new RedirectView("applyInsurancePrices.form?insuranceId=" + target.getInsuranceId()));
		}

		try {
			int updated = billingService.applyInsurancePrices(target.getInsuranceId(), source.getInsuranceId());
			request.getSession().setAttribute(WebConstants.OPENMRS_MSG_ATTR,
					"Copied prices from " + source.getName() + " to " + target.getName() + ". Updated " + updated
							+ " billable service(s).");
			log.info("Applied insurance prices from " + source.getInsuranceId() + " to " + target.getInsuranceId()
					+ ", updated " + updated);
		} catch (Exception e) {
			log.error("Unable to apply insurance prices", e);
			request.getSession().setAttribute(WebConstants.OPENMRS_ERROR_ATTR,
					"The prices could not be applied. " + e.getMessage());
			return new ModelAndView(new RedirectView("applyInsurancePrices.form?insuranceId=" + target.getInsuranceId()));
		}

		return new ModelAndView(new RedirectView("billableService.list?insuranceId=" + target.getInsuranceId()));
	}

	private List<Insurance> sameCategoryInsurances(Insurance target) {
		List<Insurance> matches = new ArrayList<Insurance>();
		for (Insurance insurance : InsuranceUtil.getInsurances(true)) {
			if (insurance.getInsuranceId() != null && !insurance.getInsuranceId().equals(target.getInsuranceId())
					&& sameCategory(target, insurance)) {
				matches.add(insurance);
			}
		}
		return matches;
	}

	private boolean sameCategory(Insurance left, Insurance right) {
		String leftCategory = left.getCategory() == null ? "" : left.getCategory().trim();
		String rightCategory = right.getCategory() == null ? "" : right.getCategory().trim();
		return leftCategory.equalsIgnoreCase(rightCategory);
	}

	private Integer parseId(String value) {
		if (value == null || value.trim().isEmpty()) {
			return null;
		}
		try {
			return Integer.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
