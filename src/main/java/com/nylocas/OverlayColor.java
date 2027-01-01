package com.nylocas;

import java.awt.Color;
import java.util.Objects;
import net.runelite.client.ui.overlay.components.ComponentConstants;

final class OverlayColor
{
	private static volatile Color clientColor = ComponentConstants.STANDARD_BACKGROUND_COLOR;

	private OverlayColor()
	{
	}

	static void setClientColor(Color color)
	{
		clientColor = color != null ? color : ComponentConstants.STANDARD_BACKGROUND_COLOR;
	}

	static Color clientColor()
	{
		Color color = clientColor;
		return color != null ? color : ComponentConstants.STANDARD_BACKGROUND_COLOR;
	}

	static boolean same(Color left, Color right)
	{
		return Objects.equals(left, right);
	}

	static Color chosen(boolean override, Color pluginColor, Color clientColor)
	{
		if (override && pluginColor != null)
		{
			return pluginColor;
		}
		return clientColor != null ? clientColor : ComponentConstants.STANDARD_BACKGROUND_COLOR;
	}
}
