package com.nylocas;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EventPanelSelectorTest
{
	@Test
	public void putsOwnTeamFirstAndKeepsTheRestInOrder()
	{
		EventTeam red = team(4, "Red");
		EventTeam blue = team(5, "Blue");
		EventTeam green = team(6, "Green");
		List<EventTeam> ordered = EventPanel.selectorTeams(List.of(red, blue, green), 5);
		assertEquals(List.of(blue, red, green), ordered);
	}

	@Test
	public void keepsOrderWhenOwnTeamIsAlreadyFirst()
	{
		EventTeam red = team(4, "Red");
		EventTeam blue = team(5, "Blue");
		List<EventTeam> ordered = EventPanel.selectorTeams(List.of(red, blue), 4);
		assertEquals(List.of(red, blue), ordered);
	}

	@Test
	public void keepsOrderWhenOwnTeamIsMissing()
	{
		EventTeam red = team(4, "Red");
		EventTeam blue = team(5, "Blue");
		List<EventTeam> ordered = EventPanel.selectorTeams(List.of(red, blue), 9);
		assertEquals(List.of(red, blue), ordered);
	}

	@Test
	public void skipsMissingTeams()
	{
		EventTeam red = team(4, "Red");
		EventTeam blue = team(5, "Blue");
		List<EventTeam> ordered = EventPanel.selectorTeams(Arrays.asList(red, null, blue), 5);
		assertEquals(List.of(blue, red), ordered);
	}

	@Test
	public void emptyWhenMissing()
	{
		assertTrue(EventPanel.selectorTeams(null, 4).isEmpty());
		assertTrue(EventPanel.selectorTeams(List.of(), 4).isEmpty());
	}

	@Test
	public void dropdownRowWidthIncludesPaddingRankAndPoints()
	{
		FontMetrics metrics = metrics();
		String name = "Burger enjoyers 67";
		String rank = "Tied 1st";
		String points = "149/980";
		int rankSlot = metrics.stringWidth(rank);

		assertEquals(0, EventPanel.dropdownRowWidth(null, rankSlot, name, points));
		assertEquals(12, EventPanel.dropdownRowWidth(metrics, 0, "", ""));
		assertEquals(12 + metrics.stringWidth(name), EventPanel.dropdownRowWidth(metrics, 0, name, ""));
		assertEquals(12 + metrics.stringWidth(name), EventPanel.dropdownRowWidth(metrics, 0, name, null));
		assertEquals(12 + rankSlot + 6 + metrics.stringWidth(name), EventPanel.dropdownRowWidth(metrics, rankSlot, name, ""));
		assertEquals(
			12 + rankSlot + 6 + metrics.stringWidth(name) + 6 + metrics.stringWidth(points),
			EventPanel.dropdownRowWidth(metrics, rankSlot, name, points));
	}

	@Test
	public void rankSlotWidthFitsWinnerAndTiedPlaces()
	{
		FontMetrics metrics = metrics();
		assertEquals(0, EventPanel.rankSlotWidth(null, List.of()));
		assertEquals(metrics.stringWidth("WINNER"), EventPanel.rankSlotWidth(metrics, null));

		EventTeam red = team(4, "Red");
		EventTeam blue = team(5, "Blue");
		assertEquals(metrics.stringWidth("WINNER"), EventPanel.rankSlotWidth(metrics, List.of(red, blue)));

		red.rank = "1st";
		blue.rank = "2nd";
		assertEquals(
			Math.max(metrics.stringWidth("WINNER"), Math.max(metrics.stringWidth("1st"), metrics.stringWidth("2nd"))),
			EventPanel.rankSlotWidth(metrics, List.of(red, blue)));

		EventTeam green = team(6, "Green");
		green.rank = "1st";
		assertEquals(
			Math.max(metrics.stringWidth("WINNER"), metrics.stringWidth("Tied 1st")),
			EventPanel.rankSlotWidth(metrics, Arrays.asList(red, green, null)));
	}

	private static FontMetrics metrics()
	{
		return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).getGraphics().getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 12));
	}

	private static EventTeam team(long id, String name)
	{
		EventTeam team = new EventTeam();
		team.id = id;
		team.name = name;
		return team;
	}
}
