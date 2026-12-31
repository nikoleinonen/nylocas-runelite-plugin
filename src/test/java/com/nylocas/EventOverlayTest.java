package com.nylocas;

import java.time.Instant;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventOverlayTest
{
	@Test
	public void showsOnlyWhenEnabledAndConnected()
	{
		assertFalse(EventOverlay.visible(false, false));
		assertFalse(EventOverlay.visible(false, true));
		assertFalse(EventOverlay.visible(true, false));
		assertTrue(EventOverlay.visible(true, true));
	}

	@Test
	public void formatsUtcTime()
	{
		assertEquals("16 Oct 2026 20:36 UTC", EventOverlay.utcTime(Instant.parse("2026-10-16T20:36:00Z")));
		assertEquals("16 Oct 2026 20:36 UTC", EventOverlay.utcTime(Instant.parse("2026-10-16T20:36:59Z")));
		assertEquals("5 Jan 2026 03:04 UTC", EventOverlay.utcTime(Instant.parse("2026-01-05T03:04:00Z")));
		assertEquals("16 Nov 2026 00:00 UTC", EventOverlay.utcTime(Instant.parse("2026-11-16T00:00:00Z")));
	}

	@Test
	public void usesFetchedCode()
	{
		assertEquals("Banana5", EventOverlay.label(true, true, "Banana5", null, null));
		assertEquals("Banana5", EventOverlay.label(true, true, " Banana5 ", null, null));
		assertEquals("", EventOverlay.label(true, true, "", null, null));
		assertEquals("", EventOverlay.label(true, true, null, null, null));
		assertEquals("", EventOverlay.label(true, true, " ", null, null));
		assertEquals("", EventOverlay.label(false, false, "", null, null));
		assertEquals("", EventOverlay.label(true, false, "Banana5", null, null));
	}

	@Test
	public void countsDownToStart()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		assertEquals("The event starts in: 2d 3h 4m 5s", EventOverlay.label(true, false, "Banana5", start, start.minusSeconds(2 * 86_400 + 3 * 3_600 + 4 * 60 + 5)));
		assertEquals("The event starts in: 1d 0s", EventOverlay.label(true, false, "", start, start.minusSeconds(86_400)));
		assertEquals("The event starts in: 3h 5s", EventOverlay.label(true, false, "", start, start.minusSeconds(3 * 3_600 + 5)));
		assertEquals("The event starts in: 1m 30s", EventOverlay.label(true, false, "", start, start.minusSeconds(90)));
		assertEquals("The event starts in: 45s", EventOverlay.label(true, false, "", start, start.minusSeconds(45)));
		assertEquals("Waiting for the event code", EventOverlay.label(true, false, "", start, start));
		assertEquals("Waiting for the event code", EventOverlay.label(true, false, "Banana5", start, start.plusSeconds(5)));
	}
}
