package com.nylocas;

import com.google.gson.annotations.SerializedName;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class EventBoard
{
	int rows;
	int cols;

	@SerializedName("team_name")
	String teamName;

	@SerializedName("event_name")
	String eventName;

	@SerializedName("event_id")
	long eventId;

	String type;

	@SerializedName("event_code")
	String eventCode;

	@SerializedName("discord_webhook_url")
	String discordWebhookUrl;

	@SerializedName("event_started")
	boolean eventStarted;

	@SerializedName("starts_at")
	String startsAt;

	@SerializedName("ends_at")
	String endsAt;

	@SerializedName("board_hidden")
	boolean boardHidden;

	@SerializedName("board_visible_at")
	String boardVisibleAt;

	String rank;

	Double points;

	@SerializedName("max_points")
	Double maxPoints;

	@SerializedName("open_row")
	int openRow;

	List<EventPlayer> players;

	List<EventTile> tiles;

	List<EventTeam> teams;

	List<EventTile> catalog;

	boolean bindOwnTeam(String loggedInName)
	{
		EventPlayer self = EventPlayer.find(players, loggedInName);
		if (self == null || self.teamId == 0)
		{
			return false;
		}
		if (catalog == null)
		{
			catalog = tiles;
		}
		return bindTeam(self.teamId);
	}

	boolean revealFetchesAtStart()
	{
		if (!boardHidden)
		{
			return false;
		}
		Instant visible = EventTime.parse(boardVisibleAt);
		Instant start = EventTime.parse(startsAt);
		return visible != null && start != null && !visible.isBefore(start);
	}

	boolean needsStartRefresh(Instant now)
	{
		return EventTime.beforeStart(EventTime.parse(startsAt), now) && !revealFetchesAtStart();
	}

	boolean bindTeam(long teamId)
	{
		EventTeam team = teamById(teamId);
		if (team == null)
		{
			return false;
		}
		teamName = team.name;
		rank = team.rank;
		points = team.points;
		openRow = team.openRow;
		tiles = viewTiles(catalog, team.tiles, team.openRow);
		return true;
	}

	EventTeam teamById(long teamId)
	{
		if (teams == null)
		{
			return null;
		}
		for (EventTeam team : teams)
		{
			if (team != null && team.id == teamId)
			{
				return team;
			}
		}
		return null;
	}

	static List<EventTile> viewTiles(List<EventTile> catalog, List<EventTile> progress, int openRow)
	{
		if (progress == null)
		{
			return List.of();
		}
		Map<Long, EventTile> byId = new HashMap<>();
		if (catalog != null)
		{
			for (EventTile tile : catalog)
			{
				if (tile != null)
				{
					byId.put(tile.id, tile);
				}
			}
		}
		List<EventTile> own = new ArrayList<>();
		for (EventTile tile : progress)
		{
			if (tile == null || tile.row < openRow)
			{
				continue;
			}
			own.add(mergeTile(tile, byId.get(tile.id)));
		}
		return own;
	}

	private static EventTile mergeTile(EventTile progress, EventTile catalog)
	{
		if (catalog == null || progress.items == null)
		{
			return progress;
		}
		Map<String, EventItem> catalogItems = new HashMap<>();
		if (catalog.items != null)
		{
			for (EventItem item : catalog.items)
			{
				if (item != null && item.key != null)
				{
					catalogItems.put(item.key, item);
				}
			}
		}
		for (EventItem item : progress.items)
		{
			if (item == null || item.key == null)
			{
				continue;
			}
			EventItem source = catalogItems.get(item.key);
			if (source == null)
			{
				continue;
			}
			item.runeliteIds = source.runeliteIds;
			item.sources = source.sources;
		}
		return progress;
	}
}
