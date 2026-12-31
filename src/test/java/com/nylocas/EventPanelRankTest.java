package com.nylocas;

import java.awt.Color;
import net.runelite.client.ui.ColorScheme;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPanelRankTest
{
	@Test
	public void colorsThePodium()
	{
		assertEquals(new Color(0xe4c56a), EventPanel.rankColor("WINNER"));
		assertEquals(new Color(0xe4c56a), EventPanel.rankColor("1st"));
		assertEquals(new Color(0xc5c9d0), EventPanel.rankColor("2nd"));
		assertEquals(new Color(0xc4894a), EventPanel.rankColor("3rd"));
		assertEquals(ColorScheme.TEXT_COLOR, EventPanel.rankColor("4th"));
	}

	@Test
	public void pointsLabel()
	{
		assertEquals("70/1000", EventPanel.pointsLabel(70.4, 1000.0));
		assertEquals("71/1000", EventPanel.pointsLabel(70.5, 1000.0));
		assertEquals("", EventPanel.pointsLabel(null, 1000.0));
		assertEquals("", EventPanel.pointsLabel(70.0, null));
	}

	@Test
	public void teamColor()
	{
		assertEquals(new Color(0x25845C), EventPanel.teamColor(true));
		assertEquals(new Color(0xD83D58), EventPanel.teamColor(false));
	}

	@Test
	public void fetchStatus()
	{
		assertEquals("The event has ended", EventPanel.fetchStatus("event has ended"));
		assertEquals("Invalid key", EventPanel.fetchStatus("unauthorized"));
		assertEquals("Invalid key", EventPanel.fetchStatus("not found"));
		assertEquals("Could not fetch event", EventPanel.fetchStatus("Could not fetch event"));
	}

	@Test
	public void setupHint()
	{
		assertEquals(
			EventPanel.CONNECT_HINT + "\n\nSet key in config",
			EventPanel.setupHint(false, ""));
		assertEquals(EventPanel.CONNECT_HINT, EventPanel.setupHint(false, "plugin_key_abc"));
		assertEquals("Set key in config", EventPanel.setupHint(true, ""));
		assertEquals("", EventPanel.setupHint(true, "plugin_key_abc"));
	}
}
