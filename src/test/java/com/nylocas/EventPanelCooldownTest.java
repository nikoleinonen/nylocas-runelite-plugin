package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPanelCooldownTest
{
	@Test
	public void showsRemainingSeconds()
	{
		assertEquals("60s", EventPanel.cooldownLabel(60_000));
		assertEquals("60s", EventPanel.cooldownLabel(59_001));
		assertEquals("59s", EventPanel.cooldownLabel(59_000));
		assertEquals("1s", EventPanel.cooldownLabel(1));
		assertEquals("0s", EventPanel.cooldownLabel(0));
		assertEquals("0s", EventPanel.cooldownLabel(-5));
	}
}
