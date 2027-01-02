package com.nylocas;

import java.time.Instant;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventOverlayTest
{
	@Test
	public void showsOnlyWhenEnabledConnectedAndCoded()
	{
		assertFalse(EventOverlay.visible(false, true, "Banana5", false));
		assertFalse(EventOverlay.visible(true, false, "Banana5", false));
		assertFalse(EventOverlay.visible(true, true, "", false));
		assertFalse(EventOverlay.visible(true, true, " ", false));
		assertFalse(EventOverlay.visible(true, true, null, false));
		assertFalse(EventOverlay.visible(true, true, "Banana5", true));
		assertTrue(EventOverlay.visible(true, true, "Banana5", false));
		assertTrue(EventOverlay.visible(true, true, " Banana5 ", false));
	}

	@Test
	public void formatsUtcTime()
	{
		assertEquals("16 Oct 2026 20:36 UTC", EventOverlay.utcTime(Instant.parse("2026-10-16T20:36:00Z")));
		assertEquals("16 Oct 2026 20:36 UTC", EventOverlay.utcTime(Instant.parse("2026-10-16T20:36:59Z")));
		assertEquals("5 Jan 2026 03:04 UTC", EventOverlay.utcTime(Instant.parse("2026-01-05T03:04:00Z")));
		assertEquals("16 Nov 2026 00:00 UTC", EventOverlay.utcTime(Instant.parse("2026-11-16T00:00:00Z")));
	}
}
