package com.nylocas;

import java.time.Instant;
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
		assertEquals("Red", board.boundTeamName);
		assertEquals("1st", board.boundRank);
		assertEquals(Double.valueOf(70), board.boundPoints);
		assertEquals(1, board.boundOpenRow);
		assertEquals(1, board.viewTiles.size());
		assertEquals(2, board.viewTiles.get(0).id);
		assertEquals(List.of(4151), board.viewTiles.get(0).items.get(0).runeliteIds);
		assertEquals("abyssal_demon", board.viewTiles.get(0).items.get(0).sources.get(0).id);
		assertEquals(1, board.catalog.size());
	}

	@Test
	public void viewsAnotherTeamBoard()
	{
		EventBoard board = board();
		assertTrue(board.bindOwnTeam("Leiksa"));
		assertTrue(board.bindTeam(5));
		assertEquals("Blue", board.boundTeamName);
		assertEquals("2nd", board.boundRank);
		assertEquals(Double.valueOf(40), board.boundPoints);
		assertEquals(0, board.boundOpenRow);
		assertEquals(2, board.viewTiles.size());
		assertEquals(List.of(4151), board.viewTiles.get(1).items.get(0).runeliteIds);
	}

	@Test
	public void refusesMissingOrUnassignedName()
	{
		EventBoard board = board();
		assertFalse(board.bindOwnTeam("Other"));
		assertFalse(board.bindOwnTeam(null));
	}

	@Test
	public void startRefreshWhenBoardAlreadyVisible()
	{
		EventBoard board = board();
		board.startsAt = "2026-11-01T12:00:00Z";
		board.boardVisibleAt = "2026-11-01T11:00:00Z";
		board.boardHidden = false;
		Instant before = Instant.parse("2026-11-01T11:30:00Z");
		assertTrue(board.needsStartRefresh(before));
		assertFalse(board.revealFetchesAtStart());
		assertFalse(board.needsStartRefresh(Instant.parse("2026-11-01T12:00:00Z")));
	}

	@Test
	public void revealAtStartIsTheStartFetch()
	{
		EventBoard board = board();
		board.startsAt = "2026-11-01T12:00:00Z";
		board.boardVisibleAt = "2026-11-01T12:00:00Z";
		board.boardHidden = true;
		Instant before = Instant.parse("2026-11-01T11:30:00Z");
		assertTrue(board.revealFetchesAtStart());
		assertFalse(board.needsStartRefresh(before));
	}

	@Test
	public void startRefreshBeforeEarlyReveal()
	{
		EventBoard board = board();
		board.startsAt = "2026-11-01T12:00:00Z";
		board.boardVisibleAt = "2026-11-01T11:00:00Z";
		board.boardHidden = true;
		Instant beforeReveal = Instant.parse("2026-11-01T10:30:00Z");
		assertFalse(board.revealFetchesAtStart());
		assertTrue(board.needsStartRefresh(beforeReveal));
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

		EventItem blueItem = new EventItem();
		blueItem.key = "abyssal_whip";
		blueItem.approved = 0;
		EventTile blueLocked = new EventTile();
		blueLocked.id = 1;
		blueLocked.row = 0;
		blueLocked.items = List.of(blueItem);
		EventTile blueOpen = new EventTile();
		blueOpen.id = 2;
		blueOpen.row = 1;
		EventItem blueOpenItem = new EventItem();
		blueOpenItem.key = "abyssal_whip";
		blueOpen.items = List.of(blueOpenItem);

		EventTeam blue = new EventTeam();
		blue.id = 5;
		blue.name = "Blue";
		blue.rank = "2nd";
		blue.points = 40.0;
		blue.openRow = 0;
		blue.tiles = List.of(blueLocked, blueOpen);

		EventBoard board = new EventBoard();
		board.players = List.of(player);
		board.teams = List.of(team, blue);
		board.catalog = List.of(catalog);
		return board;
	}
}
