/**
 * 
 */
package org.openmrs.module.mohbilling.businesslogic;

import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.model.InsurancePolicy;
import org.openmrs.module.mohbilling.model.ThirdPartyBill;
import org.openmrs.module.mohbilling.service.BillingService;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author emr
 *
 */
public class ThirdPartyBillUtil {
	
	/**
	 * Offers the BillingService to be use to talk to the DB
	 * 
	 * @return the BillingService
	 */
	private static BillingService getService() {

		return Context.getService(BillingService.class);
	}

	public static ThirdPartyBill saveThirdPartyBill(ThirdPartyBill thirdBill) {
		if (thirdBill != null) {
			getService().saveThirdPartyBill(thirdBill);
			
			return thirdBill;
		}

		return null;
	}
	public static ThirdPartyBill createThirdPartyBill(InsurancePolicy ip,BigDecimal totalAmount){
		if (ip == null || ip.getThirdParty() == null) {
			return null;
		}
		BigDecimal[] shares = ConsommationUtil.splitShares(totalAmount, ip);
		ThirdPartyBill thirdPartyBill = new ThirdPartyBill();
		thirdPartyBill.setAmount(shares[2]);
		thirdPartyBill.setCreatedDate(new Date());
		thirdPartyBill.setCreator(Context.getAuthenticatedUser());
		thirdPartyBill.setVoided(false);
		return saveThirdPartyBill(thirdPartyBill);
	}
	
	
}
