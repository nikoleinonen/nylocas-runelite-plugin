package com.nylocas;

import java.awt.Color;
import net.runelite.client.util.ColorUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LoginTextTest
{
	@Test
	public void writesLoginLines()
	{
		assertEquals(
			ColorUtil.wrapWithColorTag("Connected to Nylocas event Summer Bingo as Blue", Color.RED),
			LoginText.connected("Summer Bingo</col>", "<col=ffffff>Blue"));
		assertEquals(
			ColorUtil.wrapWithColorTag("Reconnected to Nylocas event Summer Bingo as Blue", Color.RED),
			LoginText.reconnected("Summer Bingo</col>", "<col=ffffff>Blue"));
		assertEquals(
			ColorUtil.wrapWithColorTag("Connect to the Nylocas event via the side panel. Clear the key to not get this message again.", Color.RED),
			LoginText.reminder());
		assertEquals(
			ColorUtil.wrapWithColorTag("The event has started. Good luck!", Color.RED),
			LoginText.started());
	}
}
