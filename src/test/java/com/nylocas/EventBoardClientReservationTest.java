package com.nylocas;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class EventBoardClientReservationTest
{
	@Test
	public void progressLeavesAnUploadInFlight()
	{
		EventItem item = item();
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));

		EventBoardClient.applyServerProgress(tiles, 4, "crystal_weapon_seed", 0, 1, false, null, null);

		assertEquals(1, item.reserved);
		assertEquals(0, item.acknowledged);
		assertEquals(1, item.pending);
	}

	@Test
	public void successfulUploadStaysReservedUntilTheServerCountsIt()
	{
		EventItem item = item();
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));
		EventBoardClient.acknowledgeReservation(tiles, 4, "crystal_weapon_seed");

		assertEquals(1, item.reserved);
		assertEquals(1, item.acknowledged);

		EventBoardClient.applyServerProgress(tiles, 4, "crystal_weapon_seed", 0, 0, false, null, null);
		assertEquals(1, item.reserved);

		EventBoardClient.applyServerProgress(tiles, 4, "crystal_weapon_seed", 0, 1, false, null, null);
		assertEquals(0, item.reserved);
		assertEquals(0, item.acknowledged);
		assertEquals(1, item.pending);
	}

	@Test
	public void progressThatAlreadyLandedReleasesTheReservationOnSuccess()
	{
		EventItem item = item();
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));
		EventBoardClient.applyServerProgress(tiles, 4, "crystal_weapon_seed", 0, 1, false, null, null);
		EventBoardClient.acknowledgeReservation(tiles, 4, "crystal_weapon_seed");

		assertEquals(0, item.reserved);
		assertEquals(1, item.pending);
	}

	@Test
	public void existingServerCountIsNotTreatedAsThisUpload()
	{
		EventItem item = item();
		item.pending = 1;
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));
		EventBoardClient.acknowledgeReservation(tiles, 4, "crystal_weapon_seed");

		assertEquals(1, item.reserved);

		EventBoardClient.applyServerProgress(tiles, 4, "crystal_weapon_seed", 0, 2, false, null, null);
		assertEquals(0, item.reserved);
		assertEquals(2, item.pending);
	}

	@Test
	public void failedUploadReleasesTheInFlightReservation()
	{
		EventItem item = item();
		EventBoardClient.reserve(item);
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));

		EventBoardClient.releaseReservation(tiles, 4, "crystal_weapon_seed");
		assertEquals(1, item.reserved);
		assertFalse(EventBoardClient.releaseReservation(tiles, 9, "crystal_weapon_seed"));
	}

	@Test
	public void failedUploadDoesNotReleaseASuccessfulOne()
	{
		EventItem item = item();
		EventBoardClient.reserve(item);
		EventBoardClient.reserve(item);
		List<EventTile> tiles = List.of(tile(item));
		EventBoardClient.acknowledgeReservation(tiles, 4, "crystal_weapon_seed");

		EventBoardClient.releaseReservation(tiles, 4, "crystal_weapon_seed");

		assertEquals(1, item.reserved);
		assertEquals(1, item.acknowledged);
	}

	@Test
	public void refreshKeepsAnUploadTheFetchedBoardDoesNotShow()
	{
		EventItem reserved = item();
		EventBoardClient.reserve(reserved);
		EventItem fetched = item();
		List<EventTile> installed = EventBoardClient.copyTiles(List.of(tile(fetched)));

		EventBoardClient.carryReservations(List.of(tile(reserved)), installed);

		EventItem live = installed.get(0).items.get(0);
		assertEquals(0, fetched.reserved);
		assertEquals(1, live.reserved);
		assertEquals(0, live.pending);
	}

	@Test
	public void refreshDropsAReservationTheFetchedBoardAlreadyCounts()
	{
		EventItem reserved = item();
		EventBoardClient.reserve(reserved);
		EventBoardClient.acknowledgeReservation(List.of(tile(reserved)), 4, "crystal_weapon_seed");
		EventItem fetched = item();
		fetched.pending = 1;
		List<EventTile> installed = EventBoardClient.copyTiles(List.of(tile(fetched)));

		EventBoardClient.carryReservations(List.of(tile(reserved)), installed);

		assertEquals(0, installed.get(0).items.get(0).reserved);
		assertEquals(1, installed.get(0).items.get(0).pending);
	}

	private static EventItem item()
	{
		EventItem item = new EventItem();
		item.key = "crystal_weapon_seed";
		item.count = 2;
		return item;
	}

	private static EventTile tile(EventItem item)
	{
		EventTile tile = new EventTile();
		tile.id = 4;
		tile.items = List.of(item);
		return tile;
	}
}
