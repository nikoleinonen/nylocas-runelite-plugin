package com.nylocas;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventBoardBindTest
{
	@Test
	public void bindsOwnTeamFromRosterName()
	{
		EventBoard board = board();
		assertTrue(board.bindOwnTeam("Leiksa"));
		assertEquals("Red", board.teamName);
		assertEquals("1st", board.rank);
		assertEquals(Double.valueOf(70), board.points);
		assertEquals(1, board.openRow);
		assertEquals(1, board.tiles.size());
		assertEquals(2, board.tiles.get(0).id);
		assertEquals(List.of(4151), board.tiles.get(0).items.get(0).runeliteIds);
		assertEquals("abyssal_demon", board.tiles.get(0).items.get(0).sources.get(0).id);
	}

	@Test
	public void refusesMissingOrUnassignedName()
	{
		EventBoard board = board();
		assertFalse(board.bindOwnTeam("Other"));
		assertFalse(board.bindOwnTeam(null));
	}

	private static EventBoard board()
	{
		EventPlayer player = new EventPlayer();
		player.id = 9;
		player.name = "Leiksa";
		player.teamId = 4;

		EventSource source = new EventSource();
		source.id = "abyssal_demon";
		EventItem catalogItem = new EventItem();
		catalogItem.key = "abyssal_whip";
		catalogItem.runeliteIds = List.of(4151);
		catalogItem.sources = List.of(source);
		EventTile catalog = new EventTile();
		catalog.id = 2;
		catalog.row = 1;
		catalog.items = List.of(catalogItem);

		EventItem progressItem = new EventItem();
		progressItem.key = "abyssal_whip";
		progressItem.approved = 1;
		EventTile locked = new EventTile();
		locked.id = 1;
		locked.row = 0;
		EventTile open = new EventTile();
		open.id = 2;
		open.row = 1;
		open.items = List.of(progressItem);

		EventTeam team = new EventTeam();
		team.id = 4;
		team.name = "Red";
		team.rank = "1st";
		team.points = 70.0;
		team.openRow = 1;
		team.tiles = List.of(locked, open);

		EventBoard board = new EventBoard();
		board.players = List.of(player);
		board.teams = List.of(team);
		board.tiles = List.of(catalog);
		return board;
	}
}
