package com.nylocas;

import java.awt.Color;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class OverlayColorTest
{
	@Test
	public void followsOverlayColorUntilOverridden()
	{
		Color plugin = new Color(10, 20, 30, 40);
		Color client = new Color(70, 61, 50, 156);
		assertSame(client, OverlayColor.chosen(false, plugin, client));
		assertSame(plugin, OverlayColor.chosen(true, plugin, client));
		assertSame(ComponentConstants.STANDARD_BACKGROUND_COLOR, OverlayColor.chosen(false, plugin, null));
		assertSame(client, OverlayColor.chosen(true, null, client));
	}

	@Test
	public void comparesOverlayColors()
	{
		Color color = new Color(70, 61, 50, 156);
		assertTrue(OverlayColor.same(color, new Color(70, 61, 50, 156)));
		assertFalse(OverlayColor.same(color, new Color(70, 61, 50, 200)));
		assertFalse(OverlayColor.same(null, color));
	}
}
