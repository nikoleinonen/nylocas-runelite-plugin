package com.nylocas;

import java.awt.Color;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.Text;

final class LoginText
{
	private static final String CONNECT_REMINDER = "Connect to the Nylocas event via the side panel. Clear the key to not get this message again.";

	private LoginText()
	{
	}

	static String connected(String eventName, String teamName)
	{
		return red("Connected to Nylocas event " + plain(eventName) + " as " + plain(teamName));
	}

	static String reconnected(String eventName, String teamName)
	{
		return red("Reconnected to Nylocas event " + plain(eventName) + " as " + plain(teamName));
	}

	static String reminder()
	{
		return red(CONNECT_REMINDER);
	}

	static String started()
	{
		return red("The event has started. Good luck!");
	}

	private static String red(String line)
	{
		return ColorUtil.wrapWithColorTag(line, Color.RED);
	}

	private static String plain(String value)
	{
		return value == null ? "" : Text.removeTags(value);
	}
}
