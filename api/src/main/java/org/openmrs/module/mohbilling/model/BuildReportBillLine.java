package org.openmrs.module.mohbilling.model;

import java.math.BigDecimal;

/**
 * One Bill Report ETL line for the Build Report admission comparison.
 */
public class BuildReportBillLine {

	private String productName;
	private BigDecimal quantity;
	private BigDecimal unitCost;
	private BigDecimal totalInvoice;
	private BigDecimal coPayment;
	private BigDecimal rssbPayment;

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getUnitCost() {
		return unitCost;
	}

	public void setUnitCost(BigDecimal unitCost) {
		this.unitCost = unitCost;
	}

	public BigDecimal getTotalInvoice() {
		return totalInvoice;
	}

	public void setTotalInvoice(BigDecimal totalInvoice) {
		this.totalInvoice = totalInvoice;
	}

	public BigDecimal getCoPayment() {
		return coPayment;
	}

	public void setCoPayment(BigDecimal coPayment) {
		this.coPayment = coPayment;
	}

	public BigDecimal getRssbPayment() {
		return rssbPayment;
	}

	public void setRssbPayment(BigDecimal rssbPayment) {
		this.rssbPayment = rssbPayment;
	}
}
