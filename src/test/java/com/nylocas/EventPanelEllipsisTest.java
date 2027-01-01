package com.nylocas;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.image.BufferedImage;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EventPanelEllipsisTest
{
	@Test
	public void keepsShortTitle()
	{
		FontMetrics metrics = metrics();
		assertEquals("Hammer", EventPanel.ellipsize("Hammer", metrics, 200));
	}

	@Test
	public void clipsLongTitleToWidth()
	{
		FontMetrics metrics = metrics();
		String title = "SUPER LONG AND STUPID NAME FOR NO REASON";
		int width = metrics.stringWidth("SUPER LONG AND STUPID NAME...");
		String shown = EventPanel.ellipsize(title, metrics, width);
		assertTrue(shown.endsWith("..."));
		assertTrue(shown.length() < title.length());
		assertTrue(metrics.stringWidth(shown) <= width);
		assertTrue(title.startsWith(shown.substring(0, shown.length() - 3)));
	}

	@Test
	public void emptyWhenMissing()
	{
		assertEquals("", EventPanel.ellipsize(null, metrics(), 80));
		assertEquals("", EventPanel.ellipsize("", metrics(), 80));
	}

	private static FontMetrics metrics()
	{
		BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		return image.getGraphics().getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 12));
	}
}
