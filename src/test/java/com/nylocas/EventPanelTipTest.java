package com.nylocas;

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
			"<html><b>Allowed from</b><br>Goblin</html>",
			EventPanel.itemTip(item));
	}

	@Test
	public void listsEachSource()
	{
		EventItem item = item("The Corrupted Gauntlet", "The Gauntlet");
		assertEquals(
			"<html><b>Allowed from</b><br>The Corrupted Gauntlet<br>The Gauntlet</html>",
			EventPanel.itemTip(item));
	}

	@Test
	public void groupsApprovedAndPendingNames()
	{
		EventItem item = item("Goblin");
		item.approvedBy = List.of("WeirdChimp", "WeirdChimp", "WeirdChimp", "WeirdChimp", "WeirdChimp");
		item.pendingBy = List.of("WeirdChimp");
		String tip = EventPanel.itemTip(item);
		assertTrue(tip.contains("<b>Allowed from</b><br>Goblin"));
		assertTrue(tip.contains("<b>Approved submissions</b><br><font color='#25845C'>WeirdChimp ×5</font>"));
		assertTrue(tip.contains("<b>Pending submissions</b><br><font color='#E9B949'>WeirdChimp</font>"));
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
}
