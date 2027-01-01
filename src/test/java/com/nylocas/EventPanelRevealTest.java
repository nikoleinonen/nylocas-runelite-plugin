package com.nylocas;

import java.time.Instant;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPanelRevealTest
{
	@Test
	public void countsDownToReveal()
	{
		Instant reveal = Instant.parse("2026-11-12T12:00:00Z");
		assertEquals("10d 10h 18m 22s", EventPanel.boardRevealCountdown(reveal, reveal.minusSeconds(10 * 86_400 + 10 * 3_600 + 18 * 60 + 22)));
		assertEquals("1d 0s", EventPanel.boardRevealCountdown(reveal, reveal.minusSeconds(86_400)));
		assertEquals("3h 5s", EventPanel.boardRevealCountdown(reveal, reveal.minusSeconds(3 * 3_600 + 5)));
		assertEquals("1m 30s", EventPanel.boardRevealCountdown(reveal, reveal.minusSeconds(90)));
		assertEquals("45s", EventPanel.boardRevealCountdown(reveal, reveal.minusSeconds(45)));
		assertEquals("0s", EventPanel.boardRevealCountdown(reveal, reveal));
		assertEquals("0s", EventPanel.boardRevealCountdown(reveal, reveal.plusSeconds(5)));
	}

	@Test
	public void emptyWhenTimeMissing()
	{
		assertEquals("", EventPanel.boardRevealCountdown(null, Instant.parse("2026-11-12T12:00:00Z")));
		assertEquals("", EventPanel.boardRevealCountdown(Instant.parse("2026-11-12T12:00:00Z"), null));
	}
}
