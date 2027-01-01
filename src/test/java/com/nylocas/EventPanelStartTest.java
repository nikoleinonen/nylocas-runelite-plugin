package com.nylocas;

import java.time.Instant;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventPanelStartTest
{
	@Test
	public void showsOnlyWhileConnectedAndBeforeStart()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		assertFalse(EventPanel.showStartCountdown(false, start, start.minusSeconds(30)));
		assertFalse(EventPanel.showStartCountdown(true, null, start.minusSeconds(30)));
		assertFalse(EventPanel.showStartCountdown(true, start, start));
		assertFalse(EventPanel.showStartCountdown(true, start, start.plusSeconds(5)));
		assertTrue(EventPanel.showStartCountdown(true, start, start.minusSeconds(1)));
	}

	@Test
	public void countsDownToStart()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		assertEquals("2d 3h 4m 5s", EventPanel.eventStartCountdown(start, start.minusSeconds(2 * 86_400 + 3 * 3_600 + 4 * 60 + 5)));
		assertEquals("1d 0s", EventPanel.eventStartCountdown(start, start.minusSeconds(86_400)));
		assertEquals("3h 5s", EventPanel.eventStartCountdown(start, start.minusSeconds(3 * 3_600 + 5)));
		assertEquals("1m 30s", EventPanel.eventStartCountdown(start, start.minusSeconds(90)));
		assertEquals("45s", EventPanel.eventStartCountdown(start, start.minusSeconds(45)));
		assertEquals("0s", EventPanel.eventStartCountdown(start, start));
		assertEquals("0s", EventPanel.eventStartCountdown(start, start.plusSeconds(5)));
	}

	@Test
	public void emptyWhenTimeMissing()
	{
		assertEquals("", EventPanel.eventStartCountdown(null, Instant.parse("2026-10-18T18:00:00Z")));
		assertEquals("", EventPanel.eventStartCountdown(Instant.parse("2026-10-18T18:00:00Z"), null));
	}
}
