package org.openmrs.module.mohbilling.tasks;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class RematerializeReportEtlTaskTest {

	@Test
	public void parseIds_shouldSplitCommaAndWhitespaceAndDedup() {
		List<Integer> ids = RematerializeReportEtlTask.parseIds("1143443, 1144850;1145910 1143443");
		Assert.assertEquals(Arrays.asList(1143443, 1144850, 1145910), ids);
	}

	@Test
	public void parseIds_shouldReturnEmptyForBlank() {
		Assert.assertTrue(RematerializeReportEtlTask.parseIds(null).isEmpty());
		Assert.assertTrue(RematerializeReportEtlTask.parseIds("  ").isEmpty());
	}

	@Test
	public void parseIds_shouldSkipNonIntegers() {
		List<Integer> ids = RematerializeReportEtlTask.parseIds("12,abc,34");
		Assert.assertEquals(Arrays.asList(12, 34), ids);
	}

	@Test
	public void shouldClearAfterRun_shouldDefaultTrue() {
		Assert.assertTrue(RematerializeReportEtlTask.shouldClearAfterRun(null));
		Assert.assertTrue(RematerializeReportEtlTask.shouldClearAfterRun(""));
		Assert.assertTrue(RematerializeReportEtlTask.shouldClearAfterRun("true"));
		Assert.assertFalse(RematerializeReportEtlTask.shouldClearAfterRun("false"));
		Assert.assertFalse(RematerializeReportEtlTask.shouldClearAfterRun("0"));
	}

	@Test
	public void tokenValue_shouldReadConfigSegments() {
		String cfg = "VERSION=10;START=2026-08-01;IMAGING=7,23;PROCEDURES=8,9,11";
		Assert.assertEquals("7,23", RematerializeReportEtlTask.tokenValue(cfg, "IMAGING="));
		Assert.assertEquals("8,9,11", RematerializeReportEtlTask.tokenValue(cfg, "PROCEDURES="));
	}
}
