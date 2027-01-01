package com.nylocas;

import java.awt.Color;
import java.util.List;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.Text;

final class NotificationText
{
	static final String OWN_DROP = "You received {drop} for the {tile} tile";
	static final String OWN_DROP_SUBMITTED = "You received {drop} for the {tile} tile (automatically submitted)";
	static final String TEAM_DROP = "{team}: {player} received {drop} for the {tile} tile";
	static final String APPROVED = "{team}: {player}'s submission for the {tile} tile was approved";
	static final String COMPLETED = "{team} completed the {tile} tile";
	static final String REJECTED = "{team}: {player}'s submission for the {tile} tile was rejected";
	static final String REJECTED_REASON = "{team}: {player}'s submission for the {tile} tile was rejected: {reason}";
	static final String DELETED = "{team}: {player}'s submission for the {tile} tile was deleted";
	static final String RANK_LEAD = "{team} took the lead!";
	static final String RANK_WIN = "{team} won the event! Congratulations!";
	static final String RANK_TIE = "First place is tied!";

	private NotificationText()
	{
	}

	static String drop(String template, String teamName, String playerName, String dropName, String tileName, Color teamColor, Color playerColor, Color dropColor, Color tileColor)
	{
		return format(template, teamName, playerName, dropName, tileName, "", teamColor, playerColor, dropColor, tileColor, null);
	}

	static String approved(String template, String teamName, String playerName, String tileTitle, Color teamColor, Color playerColor, Color tileColor)
	{
		return format(template, teamName, playerName, "", tileTitle, "", teamColor, playerColor, null, tileColor, null);
	}

	static String rejected(String template, String teamName, String playerName, String tileTitle, String reason, Color teamColor, Color playerColor, Color tileColor, Color reasonColor)
	{
		return format(template, teamName, playerName, "", tileTitle, reason, teamColor, playerColor, null, tileColor, reasonColor);
	}

	static String deleted(String template, String teamName, String playerName, String tileTitle, Color teamColor, Color playerColor, Color tileColor)
	{
		return format(template, teamName, playerName, "", tileTitle, "", teamColor, playerColor, null, tileColor, null);
	}

	static String rank(String template, String leader, Color accent)
	{
		return format(template, leader, "", "", "", "", accent, null, null, null, null);
	}

	static String tied(List<String> names, String ownTeam, Color ownColor, Color enemyColor)
	{
		if (names == null || names.size() < 2)
		{
			return RANK_TIE;
		}
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < names.size(); i++)
		{
			if (i > 0)
			{
				out.append(i == names.size() - 1 ? " and " : ", ");
			}
			String name = names.get(i) == null ? "" : Text.removeTags(names.get(i));
			boolean own = ownTeam != null && !ownTeam.isEmpty() && ownTeam.equals(name);
			out.append(accent(name, own ? ownColor : enemyColor));
		}
		out.append(" are tied for first place!");
		return out.toString();
	}

	private static String format(String template, String team, String player, String drop, String tile, String reason, Color teamColor, Color playerColor, Color dropColor, Color tileColor, Color reasonColor)
	{
		String pattern = template == null ? "" : Text.removeTags(template);
		if (pattern.trim().isEmpty())
		{
			return "";
		}
		StringBuilder out = new StringBuilder();
		int cursor = 0;
		while (cursor < pattern.length())
		{
			int open = pattern.indexOf('{', cursor);
			if (open < 0)
			{
				out.append(pattern.substring(cursor));
				break;
			}
			int close = pattern.indexOf('}', open + 1);
			if (close < 0)
			{
				out.append(pattern.substring(cursor));
				break;
			}
			out.append(pattern, cursor, open);
			switch (pattern.substring(open + 1, close))
			{
				case "team":
					out.append(accent(team, teamColor));
					break;
				case "player":
					out.append(accent(player, playerColor));
					break;
				case "drop":
					out.append(accent(drop, dropColor));
					break;
				case "tile":
					out.append(accent(tile, tileColor));
					break;
				case "reason":
					out.append(accent(reason, reasonColor));
					break;
				default:
					out.append(pattern, open, close + 1);
					break;
			}
			cursor = close + 1;
		}
		return out.toString();
	}

	private static String accent(String value, Color color)
	{
		String text = value == null ? "" : Text.removeTags(value);
		if (text.isEmpty() || color == null)
		{
			return text;
		}
		return ColorUtil.wrapWithColorTag(text, color);
	}
}
