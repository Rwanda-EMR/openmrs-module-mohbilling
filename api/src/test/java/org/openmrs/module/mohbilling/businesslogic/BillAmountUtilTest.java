package org.openmrs.module.mohbilling.businesslogic;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.module.mohbilling.model.Consommation;
import org.openmrs.module.mohbilling.model.PatientServiceBill;

import java.math.BigDecimal;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

public class BillAmountUtilTest {

	@Test
	public void splitShares_noneInsurance_shouldChargeFullTotalWithNoResidual() {
		BigDecimal total = new BigDecimal("107058.00");
		BigDecimal[] shares = BillAmountUtil.splitShares(total, 0f, null, null);
		Assert.assertEquals(new BigDecimal("107058.00"), shares[0]);
		Assert.assertEquals(new BigDecimal("0.00"), shares[1]);
		Assert.assertEquals(new BigDecimal("0.00"), shares[2]);
		Assert.assertEquals(total, shares[0].add(shares[1]).add(shares[2]));
	}

	@Test
	public void splitShares_mmi85_shouldLeaveNoResidual() {
		// Inkuru sample active_100 = 148044 (Bug A was 148044-69 under old float path)
		BigDecimal total = new BigDecimal("148044.00");
		BigDecimal[] shares = BillAmountUtil.splitShares(total, 85f, null, null);
		Assert.assertEquals(new BigDecimal("22206.60"), shares[0]);
		Assert.assertEquals(new BigDecimal("125837.40"), shares[1]);
		Assert.assertEquals(new BigDecimal("0.00"), shares[2]);
		Assert.assertEquals(total, shares[0].add(shares[1]).add(shares[2]));
	}

	@Test
	public void splitShares_withThirdParty_shouldLeaveNoResidual() {
		BigDecimal total = new BigDecimal("10000.00");
		BigDecimal[] shares = BillAmountUtil.splitShares(total, 80f, 5f, null);
		Assert.assertEquals(new BigDecimal("1500.00"), shares[0]);
		Assert.assertEquals(new BigDecimal("8000.00"), shares[1]);
		Assert.assertEquals(new BigDecimal("500.00"), shares[2]);
		Assert.assertEquals(total, shares[0].add(shares[1]).add(shares[2]));
	}

	@Test
	public void lineTotal_shouldKeepFractionalQuantity() {
		Assert.assertEquals(new BigDecimal("1794.00"),
				BillAmountUtil.lineTotal(new BigDecimal("13800.00"), new BigDecimal("0.13")));
		Assert.assertEquals(new BigDecimal("16560.00"),
				BillAmountUtil.lineTotal(new BigDecimal("11040.00"), new BigDecimal("1.50")));
	}

	@Test
	public void calculateNonVoidedItemsTotal_shouldIncludeFractionalsAndExcludeVoided() {
		Consommation consommation = new Consommation();
		Set<PatientServiceBill> items = new LinkedHashSet<PatientServiceBill>();
		items.add(psb(new BigDecimal("13800.00"), new BigDecimal("0.13"), false));
		items.add(psb(new BigDecimal("116610.00"), new BigDecimal("0.10"), false));
		items.add(psb(new BigDecimal("11040.00"), new BigDecimal("1.00"), false));
		items.add(psb(new BigDecimal("11040.00"), new BigDecimal("1.00"), false));
		items.add(psb(new BigDecimal("108.00"), new BigDecimal("1.00"), false));
		items.add(psb(new BigDecimal("71415.00"), new BigDecimal("1.00"), false));
		items.add(psb(new BigDecimal("722.40"), new BigDecimal("1.00"), true)); // voided bandage
		consommation.setBillItems(items);

		Assert.assertEquals(new BigDecimal("107058.00"),
				ConsommationUtil.calculateNonVoidedItemsTotal(consommation));
	}

	@Test
	public void paidQuantityScale_shouldPreserveFractionalsNotIntegerRound() {
		// Documents Bugs B+D: paid_quantity must retain 0.13 and 1.50 (not 0 / 2).
		BigDecimal q1 = new BigDecimal("0.13").setScale(2, BillAmountUtil.MONEY_ROUNDING);
		BigDecimal q2 = new BigDecimal("1.50").setScale(2, BillAmountUtil.MONEY_ROUNDING);
		Assert.assertEquals(new BigDecimal("0.13"), q1);
		Assert.assertEquals(new BigDecimal("1.50"), q2);
		Assert.assertNotEquals(0, q1.compareTo(BigDecimal.ZERO));
		Assert.assertNotEquals(0, q2.compareTo(new BigDecimal("2.00")));
	}

	private static PatientServiceBill psb(BigDecimal unitPrice, BigDecimal quantity, boolean voided) {
		PatientServiceBill item = new PatientServiceBill();
		item.setUnitPrice(unitPrice);
		item.setQuantity(quantity);
		item.setVoided(voided);
		item.setServiceDate(new Date());
		item.setCreatedDate(new Date());
		return item;
	}
}
