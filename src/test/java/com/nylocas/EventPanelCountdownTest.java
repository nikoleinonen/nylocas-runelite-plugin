package com.nylocas;

import java.time.Instant;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventPanelCountdownTest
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
	public void formatsCountdown()
	{
		assertEquals("2d 3h 4m 5s", EventOverlay.countdown(2 * 86_400 + 3 * 3_600 + 4 * 60 + 5));
		assertEquals("1d 0s", EventOverlay.countdown(86_400));
		assertEquals("3h 5s", EventOverlay.countdown(3 * 3_600 + 5));
		assertEquals("1m 30s", EventOverlay.countdown(90));
		assertEquals("45s", EventOverlay.countdown(45));
		assertEquals("0s", EventOverlay.countdown(0));
	}

	@Test
	public void countsDownToStart()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		assertEquals("2d 3h 4m 5s", EventPanel.eventCountdown(start, start.minusSeconds(2 * 86_400 + 3 * 3_600 + 4 * 60 + 5)));
		assertEquals("1d 0s", EventPanel.eventCountdown(start, start.minusSeconds(86_400)));
		assertEquals("3h 5s", EventPanel.eventCountdown(start, start.minusSeconds(3 * 3_600 + 5)));
		assertEquals("1m 30s", EventPanel.eventCountdown(start, start.minusSeconds(90)));
		assertEquals("45s", EventPanel.eventCountdown(start, start.minusSeconds(45)));
		assertEquals("0s", EventPanel.eventCountdown(start, start));
		assertEquals("0s", EventPanel.eventCountdown(start, start.plusSeconds(5)));
	}

	@Test
	public void emptyWhenTimeMissing()
	{
		assertEquals("", EventPanel.eventCountdown(null, Instant.parse("2026-10-18T18:00:00Z")));
		assertEquals("", EventPanel.eventCountdown(Instant.parse("2026-10-18T18:00:00Z"), null));
	}

	@Test
	public void showsEndCountdownOnlyWhileConnectedAndDuringEvent()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		Instant end = Instant.parse("2026-10-19T18:00:00Z");
		assertFalse(EventPanel.showEndCountdown(false, start, end, start.plusSeconds(30)));
		assertFalse(EventPanel.showEndCountdown(true, start, null, start.plusSeconds(30)));
		assertFalse(EventPanel.showEndCountdown(true, start, end, start.minusSeconds(1)));
		assertFalse(EventPanel.showEndCountdown(true, start, end, end));
		assertFalse(EventPanel.showEndCountdown(true, start, end, end.plusSeconds(5)));
		assertTrue(EventPanel.showEndCountdown(true, start, end, start));
		assertTrue(EventPanel.showEndCountdown(true, start, end, end.minusSeconds(1)));
	}

	@Test
	public void countsDownToEnd()
	{
		Instant end = Instant.parse("2026-10-19T18:00:00Z");
		assertEquals("2d 3h 4m 5s", EventPanel.eventCountdown(end, end.minusSeconds(2 * 86_400 + 3 * 3_600 + 4 * 60 + 5)));
		assertEquals("1d 0s", EventPanel.eventCountdown(end, end.minusSeconds(86_400)));
		assertEquals("3h 5s", EventPanel.eventCountdown(end, end.minusSeconds(3 * 3_600 + 5)));
		assertEquals("1m 30s", EventPanel.eventCountdown(end, end.minusSeconds(90)));
		assertEquals("45s", EventPanel.eventCountdown(end, end.minusSeconds(45)));
		assertEquals("0s", EventPanel.eventCountdown(end, end));
		assertEquals("0s", EventPanel.eventCountdown(end, end.plusSeconds(5)));
		assertEquals("", EventPanel.eventCountdown(null, end));
		assertEquals("", EventPanel.eventCountdown(end, null));
	}

	@Test
	public void switchesHeadingFromStartToEnd()
	{
		Instant start = Instant.parse("2026-10-18T18:00:00Z");
		Instant end = Instant.parse("2026-10-19T18:00:00Z");
		assertEquals("Starts in:", EventPanel.sessionCountdownHeading(true, start, end, start.minusSeconds(1)));
		assertEquals(start, EventPanel.sessionCountdownTarget(true, start, end, start.minusSeconds(1)));
		assertEquals("Starts in: 1s", EventPanel.sessionCountdownLine(true, start, end, start.minusSeconds(1)));
		assertEquals("Ends in:", EventPanel.sessionCountdownHeading(true, start, end, start));
		assertEquals(end, EventPanel.sessionCountdownTarget(true, start, end, start));
		assertEquals("Ends in: 1d 0s", EventPanel.sessionCountdownLine(true, start, end, start));
		assertEquals("", EventPanel.sessionCountdownHeading(true, start, end, end));
		assertEquals("", EventPanel.sessionCountdownLine(true, start, end, end));
		assertEquals(null, EventPanel.sessionCountdownTarget(true, start, end, end));
		assertEquals("", EventPanel.sessionCountdownHeading(false, start, end, start.minusSeconds(1)));
		assertEquals("", EventPanel.sessionCountdownLine(false, start, end, start.minusSeconds(1)));
	}
}
