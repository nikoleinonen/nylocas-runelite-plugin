package com.nylocas;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPanelRankTest
{
	@Test
	public void colorsThePodium()
	{
		assertEquals(PanelColors.TEAM_RANK_FIRST, EventPanel.rankColor("WINNER"));
		assertEquals(PanelColors.TEAM_RANK_FIRST, EventPanel.rankColor("1st"));
		assertEquals(PanelColors.TEAM_RANK_FIRST, EventPanel.rankColor("Tied 1st"));
		assertEquals(PanelColors.TEAM_RANK_SECOND, EventPanel.rankColor("2nd"));
		assertEquals(PanelColors.TEAM_RANK_SECOND, EventPanel.rankColor("Tied 2nd"));
		assertEquals(PanelColors.TEAM_RANK_THIRD, EventPanel.rankColor("3rd"));
		assertEquals(PanelColors.TEAM_RANK_THIRD, EventPanel.rankColor("Tied 3rd"));
		assertEquals(PanelColors.TEAM_RANK_DEFAULT, EventPanel.rankColor("4th"));
		assertEquals(PanelColors.TEAM_RANK_DEFAULT, EventPanel.rankColor("Tied 4th"));
	}

	@Test
	public void tiedPlaceLabel()
	{
		EventTeam red = team(4, "Red", "1st");
		EventTeam blue = team(5, "Blue", "1st");
		EventTeam green = team(6, "Green", "3rd");
		List<EventTeam> tied = List.of(red, blue, green);
		assertEquals("Tied 1st", EventPanel.placeLabel("1st", tied));
		assertEquals("3rd", EventPanel.placeLabel("3rd", tied));
		assertEquals("WINNER", EventPanel.placeLabel("WINNER", List.of(team(4, "Red", "WINNER"), team(5, "Blue", "2nd"))));
		assertEquals("1st", EventPanel.placeLabel("1st", List.of(team(4, "Red", "1st"), team(5, "Blue", "2nd"))));
		assertEquals("", EventPanel.placeLabel("", tied));
	}

	private static EventTeam team(long id, String name, String rank)
	{
		EventTeam team = new EventTeam();
		team.id = id;
		team.name = name;
		team.rank = rank;
		return team;
	}

	@Test
	public void pointsLabel()
	{
		assertEquals("70/1000", EventPanel.pointsLabel(70.4, 1000.0));
		assertEquals("71/1000", EventPanel.pointsLabel(70.5, 1000.0));
		assertEquals("", EventPanel.pointsLabel(null, 1000.0));
		assertEquals("", EventPanel.pointsLabel(70.0, null));
	}

	@Test
	public void tilePointsLabel()
	{
		EventTile filled = new EventTile();
		filled.points = 72.4;
		filled.items = List.of(new EventItem());
		assertEquals("72", EventPanel.tilePointsLabel(filled));

		EventTile rounded = new EventTile();
		rounded.points = 72.5;
		rounded.items = List.of(new EventItem());
		assertEquals("73", EventPanel.tilePointsLabel(rounded));

		EventTile empty = new EventTile();
		empty.points = 0.0;
		empty.items = List.of();
		assertEquals("", EventPanel.tilePointsLabel(empty));

		EventTile missing = new EventTile();
		missing.items = List.of(new EventItem());
		assertEquals("", EventPanel.tilePointsLabel(missing));
		assertEquals("", EventPanel.tilePointsLabel(null));
	}

	@Test
	public void teamColor()
	{
		assertEquals(PanelColors.OWN_TEAM_NAME, EventPanel.teamColor(true));
		assertEquals(PanelColors.ENEMY_TEAM_NAME, EventPanel.teamColor(false));
	}

	@Test
	public void fetchStatus()
	{
		assertEquals("event has ended", EventPanel.fetchStatus("event has ended"));
		assertEquals("Invalid key", EventPanel.fetchStatus("unauthorized"));
		assertEquals("Invalid key", EventPanel.fetchStatus("not found"));
		assertEquals("Could not connect", EventPanel.fetchStatus("Could not connect"));
	}

	@Test
	public void setupHint()
	{
		assertEquals(
			EventPanel.CONNECT_HINT + "\n\nSet key in config",
			EventPanel.setupHint(false, ""));
		assertEquals(EventPanel.CONNECT_HINT, EventPanel.setupHint(false, "plugin_key_abc"));
		assertEquals("Set key in config", EventPanel.setupHint(true, ""));
		assertEquals(EventPanel.READY_HINT, EventPanel.setupHint(true, "plugin_key_abc"));
		assertEquals("Connect to the event below", EventPanel.READY_HINT);
	}
}
