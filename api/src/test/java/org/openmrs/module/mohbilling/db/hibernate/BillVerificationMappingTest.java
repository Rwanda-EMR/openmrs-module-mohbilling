package org.openmrs.module.mohbilling.db.hibernate;

import org.hibernate.cfg.Configuration;
import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertTrue;

public class BillVerificationMappingTest {

	/**
	 * The mapping files are in the omod; this loads the bill verification one with the api classes it maps
	 */
	@Test
	public void shouldLoadTheBillVerificationMappings() {
		File mapping = new File("../omod/src/main/resources/BillVerification.hbm.xml");
		assertTrue(mapping.getAbsolutePath() + " not found", mapping.exists());
		Configuration configuration = new Configuration();
		configuration.addFile(mapping);
		configuration.buildMappings();
	}
}
