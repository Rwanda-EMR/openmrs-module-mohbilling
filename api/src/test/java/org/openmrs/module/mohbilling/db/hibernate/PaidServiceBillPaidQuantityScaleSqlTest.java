package org.openmrs.module.mohbilling.db.hibernate;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Guards Bugs B+D: paid_quantity must be widened to decimal(20,2), not decimal(10,0).
 */
public class PaidServiceBillPaidQuantityScaleSqlTest {

	@Test
	public void liquibase_shouldWidenPaidQuantityToScale2() throws Exception {
		Path path = Paths.get("src/main/resources/liquibase.xml");
		if (!Files.exists(path)) {
			path = Paths.get("../omod/src/main/resources/liquibase.xml");
		}
		if (!Files.exists(path)) {
			path = Paths.get("omod/src/main/resources/liquibase.xml");
		}
		Assert.assertTrue("liquibase.xml not found at " + path.toAbsolutePath(), Files.exists(path));
		String liquibase = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);

		Assert.assertTrue(liquibase.contains("moh_bill_paid_service_bill_paid_quantity_scale2"));
		Assert.assertTrue(liquibase.contains("columnName=\"paid_quantity\""));
		Assert.assertTrue(liquibase.contains("newDataType=\"decimal(20,2)\""));
	}
}
