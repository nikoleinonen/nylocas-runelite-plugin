package com.nylocas;

import net.runelite.client.config.FontType;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class OverlayFontTest
{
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
}
