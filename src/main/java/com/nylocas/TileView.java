package com.nylocas;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;
import javax.swing.JToolTip;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

final class TileView extends JComponent
{
	private Image image;
	private boolean cover;
	private Integer count;
	private BufferedImage scaled;
	private Image scaledFrom;
	private int scaledWidth;
	private int scaledHeight;

	TileView()
	{
		setOpaque(false);
	}

	@Override
	public JToolTip createToolTip()
	{
		JToolTip tip = new JToolTip()
		{
			@Override
			public void updateUI()
			{
				super.updateUI();
				setOpaque(true);
				setBackground(PanelColors.BACKGROUND_COLOR);
			}
		};
		tip.setComponent(this);
		return tip;
	}

	void show(TileImages.Image tileImage)
	{
		if (tileImage == null)
		{
			image = null;
			count = null;
			clearScaled();
			return;
		}
		image = tileImage.image;
		cover = tileImage.cover;
		count = tileImage.count;
		clearScaled();
		if (image instanceof AsyncBufferedImage)
		{
			((AsyncBufferedImage) image).onLoaded(this::repaint);
		}
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		super.paintComponent(graphics);
		if (image == null)
		{
			return;
		}
		int imageWidth = image.getWidth(this);
		int imageHeight = image.getHeight(this);
		if (imageWidth <= 0 || imageHeight <= 0)
		{
			return;
		}
		int width = getWidth();
		int height = getHeight();
		if (width <= 0 || height <= 0)
		{
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		try
		{
			g.clipRect(0, 0, width, height);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			if (cover)
			{
				paintCover(g, imageWidth, imageHeight, width, height);
			}
			else
			{
				paintIcon(g, imageWidth, imageHeight, width, height);
			}
			if (!cover && count != null)
			{
				paintCount(g, width, height);
			}
		}
		finally
		{
			g.dispose();
		}
	}

	private void paintCover(Graphics2D g, int imageWidth, int imageHeight, int width, int height)
	{
		// The cell background is the completion color, so the image stays inside a rim.
		int inset = 2;
		int innerWidth = Math.max(1, width - inset * 2);
		int innerHeight = Math.max(1, height - inset * 2);
		g.clipRect(inset, inset, innerWidth, innerHeight);
		double scale = Math.max((double) innerWidth / imageWidth, (double) innerHeight / imageHeight);
		int drawnWidth = Math.max(1, (int) Math.round(imageWidth * scale));
		int drawnHeight = Math.max(1, (int) Math.round(imageHeight * scale));
		int x = inset + (innerWidth - drawnWidth) / 2;
		int y = inset + (innerHeight - drawnHeight) / 2;
		draw(g, x, y, drawnWidth, drawnHeight);
	}

	private void paintIcon(Graphics2D g, int imageWidth, int imageHeight, int width, int height)
	{
		int pad = 2;
		int boxWidth = Math.max(1, width - pad * 2);
		int boxHeight = Math.max(1, height - pad * 2);
		double scale = Math.min((double) boxWidth / imageWidth, (double) boxHeight / imageHeight);
		int drawnWidth = Math.max(1, (int) Math.round(imageWidth * scale));
		int drawnHeight = Math.max(1, (int) Math.round(imageHeight * scale));
		int x = (width - drawnWidth) / 2;
		int y = (height - drawnHeight) / 2;
		draw(g, x, y, drawnWidth, drawnHeight);
	}

	private void draw(Graphics2D g, int x, int y, int drawnWidth, int drawnHeight)
	{
		Image drawn = scaled(drawnWidth, drawnHeight);
		if (drawn instanceof BufferedImage)
		{
			g.drawImage(drawn, x, y, this);
			return;
		}
		g.drawImage(image, x, y, drawnWidth, drawnHeight, this);
	}

	private Image scaled(int drawnWidth, int drawnHeight)
	{
		if (!(image instanceof BufferedImage))
		{
			return image;
		}
		BufferedImage source = (BufferedImage) image;
		if (source.getWidth() == drawnWidth && source.getHeight() == drawnHeight)
		{
			return source;
		}
		if (scaled != null && scaledFrom == image && scaledWidth == drawnWidth && scaledHeight == drawnHeight)
		{
			return scaled;
		}
		scaled = ImageUtil.resizeImage(source, drawnWidth, drawnHeight);
		scaledFrom = image;
		scaledWidth = drawnWidth;
		scaledHeight = drawnHeight;
		return scaled;
	}

	private void clearScaled()
	{
		scaled = null;
		scaledFrom = null;
		scaledWidth = 0;
		scaledHeight = 0;
	}

	private void paintCount(Graphics2D g, int width, int height)
	{
		int size = Math.max(8, Math.min(11, height / 3));
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
		String text = TileImages.formatCount(count);
		int x = 2;
		int y = size;
		if (g.getFontMetrics().stringWidth(text) > width - 2)
		{
			return;
		}
		g.setColor(PanelColors.STACK_COUNT_SHADOW);
		g.drawString(text, x + 1, y + 1);
		g.setColor(TileImages.countColor(count));
		g.drawString(text, x, y);
	}
}
