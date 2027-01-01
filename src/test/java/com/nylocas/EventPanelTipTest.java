package com.nylocas;

import java.awt.Color;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EventPanelTipTest
{
	@Test
	public void listsSourcesUnderTitle()
	{
		EventItem item = item("Goblin");
		assertEquals(
			"<html><b><font color='" + hex(PanelColors.TILE_TOOLTIP_TITLES) + "'>Allowed from</font></b>"
				+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_SOURCE_NAME) + "'>Goblin</font></html>",
			EventPanel.itemTip(item));
	}

	@Test
	public void listsEachSource()
	{
		EventItem item = item("The Corrupted Gauntlet", "The Gauntlet");
		assertEquals(
			"<html><b><font color='" + hex(PanelColors.TILE_TOOLTIP_TITLES) + "'>Allowed from</font></b>"
				+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_SOURCE_NAME) + "'>The Corrupted Gauntlet</font>"
				+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_SOURCE_NAME) + "'>The Gauntlet</font></html>",
			EventPanel.itemTip(item));
	}

	@Test
	public void groupsApprovedAndPendingNames()
	{
		EventItem item = item("Goblin");
		item.approvedBy = List.of("WeirdChimp", "WeirdChimp", "WeirdChimp", "WeirdChimp", "WeirdChimp");
		item.pendingBy = List.of("WeirdChimp");
		String tip = EventPanel.itemTip(item);
		assertTrue(tip.contains("<b><font color='" + hex(PanelColors.TILE_TOOLTIP_TITLES) + "'>Allowed from</font></b>"
			+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_SOURCE_NAME) + "'>Goblin</font>"));
		assertTrue(tip.contains("<b><font color='" + hex(PanelColors.TILE_TOOLTIP_TITLES) + "'>Approved submissions</font></b>"
			+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_APPROVED_NAME) + "'>WeirdChimp ×5</font>"));
		assertTrue(tip.contains("<b><font color='" + hex(PanelColors.TILE_TOOLTIP_TITLES) + "'>Pending submissions</font></b>"
			+ "<br><font color='" + hex(PanelColors.TILE_TOOLTIP_PENDING_NAME) + "'>WeirdChimp</font>"));
	}

	@Test
	public void keepsSeparatePlayers()
	{
		EventItem item = item("Goblin");
		item.approvedBy = List.of("Leiksa", "Zezima", "Leiksa");
		String tip = EventPanel.itemTip(item);
		assertTrue(tip.contains("Leiksa ×2"));
		assertTrue(tip.contains("Zezima"));
		assertTrue(tip.indexOf("Leiksa ×2") < tip.indexOf("Zezima"));
	}

	private static EventItem item(String... sources)
	{
		EventItem item = new EventItem();
		item.sources = new java.util.ArrayList<>();
		for (String name : sources)
		{
			EventSource source = new EventSource();
			source.displayName = name;
			item.sources.add(source);
		}
		return item;
	}

	private static String hex(Color color)
	{
		return String.format("#%06X", color.getRGB() & 0xFFFFFF);
	}
}
