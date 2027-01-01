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
	public void dropdownRowIsWiderThanTheNameAlone()
	{
		FontMetrics metrics = metrics();
		int nameOnly = EventPanel.dropdownRowWidth(metrics, 0, "Burger enjoyers 67", "");
		int fullRow = EventPanel.dropdownRowWidth(metrics, metrics.stringWidth("Tied 1st"), "Burger enjoyers 67", "149/980");
		assertTrue(fullRow > nameOnly);
		assertTrue(fullRow > metrics.stringWidth("Burger enjoyers 67"));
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
