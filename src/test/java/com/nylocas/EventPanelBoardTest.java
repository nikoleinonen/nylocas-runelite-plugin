package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPanelBoardTest
{
	@Test
	public void cellHeightIsThreeQuartersOfWidth()
	{
		assertEquals(30, EventPanel.cellHeight(40));
		assertEquals(3, EventPanel.cellHeight(4));
		assertEquals(3, EventPanel.cellHeight(5));
		assertEquals(1, EventPanel.cellHeight(1));
		assertEquals(1, EventPanel.cellHeight(0));
		assertEquals(1, EventPanel.cellHeight(-8));
	}
}
