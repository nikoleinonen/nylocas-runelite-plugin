package com.nylocas;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TileViewTest
{
	@Test
	public void paintsScaledIcon()
	{
		BufferedImage painted = paint(solid(36, 36, Color.RED, BufferedImage.TYPE_INT_ARGB), false, null);

		assertFalse(opaque(painted, 1, 15));
		assertFalse(opaque(painted, 20, 0));
		assertTrue(opaque(painted, 20, 15));
		assertEquals(Color.RED.getRGB(), painted.getRGB(20, 15));
		assertEquals(7, firstOpaqueX(painted, 15));
		assertEquals(32, lastOpaqueX(painted, 15));
		assertEquals(2, firstOpaqueY(painted, 20));
		assertEquals(27, lastOpaqueY(painted, 20));
	}

	@Test
	public void paintsCoverImage()
	{
		BufferedImage painted = paint(solid(512, 384, Color.BLUE, BufferedImage.TYPE_INT_RGB), true, null);

		assertFalse(opaque(painted, 0, 15));
		assertFalse(opaque(painted, 1, 15));
		assertFalse(opaque(painted, 20, 0));
		assertFalse(opaque(painted, 20, 1));
		assertFalse(opaque(painted, 38, 15));
		assertFalse(opaque(painted, 20, 28));
		assertTrue(opaque(painted, 2, 15));
		assertTrue(opaque(painted, 20, 15));
		assertTrue(opaque(painted, 37, 15));
		assertEquals(Color.BLUE.getRGB(), painted.getRGB(20, 15) | 0xFF000000);
	}

	@Test
	public void paintsStackCountOnIcon()
	{
		BufferedImage withoutCount = paint(solid(36, 36, Color.RED, BufferedImage.TYPE_INT_ARGB), false, null);
		BufferedImage withCount = paint(solid(36, 36, Color.RED, BufferedImage.TYPE_INT_ARGB), false, 5);

		assertTrue(countPixels(withCount) > 0);
		assertEquals(0, countPixels(withoutCount));
		assertTrue(differsInCountArea(withoutCount, withCount));
	}

	@Test
	public void skipsStackCountOnCover()
	{
		BufferedImage withoutCount = paint(solid(512, 384, Color.BLUE, BufferedImage.TYPE_INT_RGB), true, null);
		BufferedImage withCount = paint(solid(512, 384, Color.BLUE, BufferedImage.TYPE_INT_RGB), true, 5);

		assertEquals(0, countPixels(withCount));
		assertFalse(differsInCountArea(withoutCount, withCount));
	}

	private static BufferedImage paint(BufferedImage source, boolean cover, Integer count)
	{
		TileView view = new TileView();
		view.setSize(40, 30);
		view.show(new TileImages.Image(source, cover, count));

		BufferedImage painted = new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = painted.createGraphics();
		view.paint(graphics);
		graphics.dispose();
		return painted;
	}

	private static BufferedImage solid(int width, int height, Color color, int type)
	{
		BufferedImage image = new BufferedImage(width, height, type);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(color);
		graphics.fillRect(0, 0, width, height);
		graphics.dispose();
		return image;
	}

	private static boolean opaque(BufferedImage image, int x, int y)
	{
		return (image.getRGB(x, y) >>> 24) != 0;
	}

	private static int firstOpaqueX(BufferedImage image, int y)
	{
		for (int x = 0; x < image.getWidth(); x++)
		{
			if (opaque(image, x, y))
			{
				return x;
			}
		}
		return -1;
	}

	private static int lastOpaqueX(BufferedImage image, int y)
	{
		for (int x = image.getWidth() - 1; x >= 0; x--)
		{
			if (opaque(image, x, y))
			{
				return x;
			}
		}
		return -1;
	}

	private static int firstOpaqueY(BufferedImage image, int x)
	{
		for (int y = 0; y < image.getHeight(); y++)
		{
			if (opaque(image, x, y))
			{
				return y;
			}
		}
		return -1;
	}

	private static int lastOpaqueY(BufferedImage image, int x)
	{
		for (int y = image.getHeight() - 1; y >= 0; y--)
		{
			if (opaque(image, x, y))
			{
				return y;
			}
		}
		return -1;
	}

	private static int countPixels(BufferedImage image)
	{
		int found = 0;
		for (int y = 0; y < 14; y++)
		{
			for (int x = 0; x < 16; x++)
			{
				int rgb = image.getRGB(x, y);
				if (isCountColor(rgb))
				{
					found++;
				}
			}
		}
		return found;
	}

	private static boolean differsInCountArea(BufferedImage left, BufferedImage right)
	{
		for (int y = 0; y < 14; y++)
		{
			for (int x = 0; x < 16; x++)
			{
				if (left.getRGB(x, y) != right.getRGB(x, y))
				{
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isCountColor(int rgb)
	{
		Color color = new Color(rgb, true);
		if (color.getAlpha() == 0)
		{
			return false;
		}
		return color.equals(PanelColors.STACK_COUNT_UNDER_100K)
			|| color.equals(PanelColors.STACK_COUNT_SHADOW)
			|| (color.getRed() > 200 && color.getGreen() > 200 && color.getBlue() < 80);
	}
}
