package com.nylocas;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Locale;
import net.runelite.client.util.Text;

final class EventPlayer
{
	long id;
	String name;

	@SerializedName("team_id")
	long teamId;

	static long playerId(List<EventPlayer> players, String name)
	{
		EventPlayer player = find(players, name);
		return player == null ? 0 : player.id;
	}

	static long teamId(List<EventPlayer> players, String name)
	{
		EventPlayer player = find(players, name);
		return player == null ? 0 : player.teamId;
	}

	static EventPlayer find(List<EventPlayer> players, String name)
	{
		String key = playerKey(name);
		if (key.isEmpty() || players == null)
		{
			return null;
		}
		for (EventPlayer player : players)
		{
			if (player != null && key.equals(playerKey(player.name)))
			{
				return player;
			}
		}
		return null;
	}

	private static String playerKey(String name)
	{
		if (name == null)
		{
			return "";
		}
		return Text.removeTags(name).replace('\u00A0', ' ').trim().toLowerCase(Locale.ROOT);
	}
}
