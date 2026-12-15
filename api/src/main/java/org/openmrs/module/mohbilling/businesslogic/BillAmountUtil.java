package org.openmrs.module.mohbilling.businesslogic;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money-safe bill share helpers so PatientBill / InsuranceBill / ThirdPartyBill
 * amounts stay consistent with Σ(non-voided PSB qty × unitPrice) with no residual.
 */
public final class BillAmountUtil {

	public static final int MONEY_SCALE = 2;
	public static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_UP;

	private BillAmountUtil() {
	}

	public static BigDecimal money(BigDecimal value) {
		if (value == null) {
			return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
		}
		return value.setScale(MONEY_SCALE, MONEY_ROUNDING);
	}

	public static BigDecimal lineTotal(BigDecimal unitPrice, BigDecimal quantity) {
		BigDecimal price = unitPrice != null ? unitPrice : BigDecimal.ZERO;
		BigDecimal qty = quantity != null ? quantity : BigDecimal.ZERO;
		return money(price.multiply(qty));
	}

	/**
	 * Splits a 100% total into patient / insurance / third-party shares.
	 * Insurance and third-party are percentage (or flat-fee) rounded to money scale;
	 * patient receives the remainder so shares always sum to {@code total}.
	 *
	 * @return [patientAmount, insuranceAmount, thirdPartyAmount]
	 */
	public static BigDecimal[] splitShares(BigDecimal totalAmount, Float insuranceRatePercent,
			Float thirdPartyRatePercent, BigDecimal flatFee) {
		BigDecimal total = money(totalAmount);

		if (flatFee != null && flatFee.compareTo(BigDecimal.ZERO) > 0) {
			// Match historical createPatientBill: patient amount is zero when flat fee applies;
			// insurance keeps percentage of total. Third party unused in that path.
			BigDecimal insurance = percentOf(total, insuranceRatePercent);
			return new BigDecimal[] { money(BigDecimal.ZERO), insurance, money(BigDecimal.ZERO) };
		}

		BigDecimal insurance = percentOf(total, insuranceRatePercent);
		BigDecimal thirdParty = percentOf(total, thirdPartyRatePercent);
		BigDecimal patient = money(total.subtract(insurance).subtract(thirdParty));
		return new BigDecimal[] { patient, insurance, thirdParty };
	}

	public static BigDecimal percentOf(BigDecimal total, Float ratePercent) {
		if (total == null || ratePercent == null || ratePercent.floatValue() == 0f) {
			return money(BigDecimal.ZERO);
		}
		return total.multiply(BigDecimal.valueOf(ratePercent.doubleValue()))
				.divide(BigDecimal.valueOf(100), MONEY_SCALE, MONEY_ROUNDING);
	}
}
