package com.nylocas;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;

import static net.runelite.api.MenuAction.RUNELITE_OVERLAY_CONFIG;
import static net.runelite.client.ui.overlay.OverlayManager.OPTION_CONFIGURE;

final class EventOverlay extends OverlayPanel
{
	private static final DateTimeFormatter UTC_TIME = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.ENGLISH).withZone(ZoneOffset.UTC);

	private final NylocasConfig config;
	private final NylocasPlugin plugin;

	EventOverlay(NylocasConfig config, NylocasPlugin plugin)
	{
		this.config = config;
		this.plugin = plugin;
		setPosition(OverlayPosition.TOP_CENTER);
		getMenuEntries().add(new OverlayMenuEntry(RUNELITE_OVERLAY_CONFIG, OPTION_CONFIGURE, "Nylocas overlay"));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		String code = text(plugin.eventCode());
		if (!visible(config.displayOverlay(), plugin.eventLoaded(), code, plugin.eventAfterEnd()))
		{
			return null;
		}
		Font font = plugin.overlayFont();
		if (font != null)
		{
			graphics.setFont(font);
		}
		Color background = plugin.overlayColor();
		if (background != null)
		{
			setPreferredColor(background);
		}
		String time = utcTime(Instant.now());
		String shown = code + " " + time;
		panelComponent.setPreferredSize(new Dimension(graphics.getFontMetrics().stringWidth(shown) + 10, 0));
		panelComponent.getChildren().add(LineComponent.builder()
			.left(code)
			.leftColor(config.codeColor())
			.right(time)
			.rightColor(config.timeColor())
			.build());
		return super.render(graphics);
	}

	static boolean visible(boolean displayOverlay, boolean eventLoaded, String eventCode, boolean afterEnd)
	{
		return displayOverlay && eventLoaded && !afterEnd && !text(eventCode).isEmpty();
	}

	static String utcTime(Instant instant)
	{
		return UTC_TIME.format(instant) + " UTC";
	}

	static String countdown(long seconds)
	{
		long days = seconds / 86_400;
		long hours = (seconds % 86_400) / 3_600;
		long minutes = (seconds % 3_600) / 60;
		long remainingSeconds = seconds % 60;
		StringBuilder text = new StringBuilder();
		if (days > 0)
		{
			text.append(days).append('d');
		}
		if (hours > 0)
		{
			if (text.length() > 0)
			{
				text.append(' ');
			}
			text.append(hours).append('h');
		}
		if (minutes > 0)
		{
			if (text.length() > 0)
			{
				text.append(' ');
			}
			text.append(minutes).append('m');
		}
		if (text.length() > 0)
		{
			text.append(' ');
		}
		text.append(remainingSeconds).append('s');
		return text.toString();
	}

	private static String text(String value)
	{
		return value == null ? "" : value.trim();
	}
}
