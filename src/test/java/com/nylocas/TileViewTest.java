package com.nylocas;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TileViewTest
{
	@Test
	public void paintsScaledIcon()
	{
		BufferedImage source = new BufferedImage(36, 36, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = source.createGraphics();
		g.setColor(Color.RED);
		g.fillRect(0, 0, 36, 36);
		g.dispose();

		TileView view = new TileView();
		view.setSize(40, 30);
		view.show(new TileImages.Image(source, false, null));

		BufferedImage painted = new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB);
		Graphics2D paint = painted.createGraphics();
		view.paint(paint);
		paint.dispose();

		assertTrue(hasOpaquePixel(painted));
		assertEquals(40, view.getWidth());
		assertEquals(30, view.getHeight());
	}

	@Test
	public void paintsCoverImage()
	{
		BufferedImage source = new BufferedImage(512, 384, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = source.createGraphics();
		g.setColor(Color.BLUE);
		g.fillRect(0, 0, 512, 384);
		g.dispose();

		TileView view = new TileView();
		view.setSize(40, 30);
		view.show(new TileImages.Image(source, true, null));

		BufferedImage painted = new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB);
		Graphics2D paint = painted.createGraphics();
		view.paint(paint);
		paint.dispose();

		assertTrue(hasOpaquePixel(painted));
	}

	private static boolean hasOpaquePixel(BufferedImage image)
	{
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if ((image.getRGB(x, y) >>> 24) != 0)
				{
					return true;
				}
			}
		}
		return false;
	}
}
