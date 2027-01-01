package com.nylocas;

import java.awt.Color;
import java.time.Instant;
import net.runelite.client.config.FontType;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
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
	public void followsInterfaceFontUntilOverridden()
	{
		assertSame(FontType.SMALL, OverlayFont.chosen(false, FontType.BOLD, FontType.SMALL));
		assertSame(FontType.BOLD, OverlayFont.chosen(true, FontType.BOLD, FontType.SMALL));
		assertSame(FontType.REGULAR, OverlayFont.chosen(false, FontType.BOLD, null));
		assertSame(FontType.SMALL, OverlayFont.chosen(true, null, FontType.SMALL));
	}

	@Test
	public void comparesFontFamilySizeAndStyle()
	{
		assertTrue(OverlayFont.same(FontType.REGULAR, FontType.REGULAR));
		assertTrue(OverlayFont.same(FontType.SMALL.withSize(18), FontType.SMALL.withSize(18)));
		assertFalse(OverlayFont.same(FontType.SMALL, FontType.REGULAR));
		assertFalse(OverlayFont.same(FontType.REGULAR, FontType.REGULAR.withBold(true)));
		assertFalse(OverlayFont.same(FontType.REGULAR, FontType.REGULAR.withSize(18)));
		assertFalse(OverlayFont.same(null, FontType.REGULAR));
	}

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
