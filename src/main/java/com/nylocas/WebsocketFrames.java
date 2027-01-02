package com.nylocas;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongPredicate;
import java.util.function.Supplier;
import net.runelite.client.util.Text;

final class WebsocketFrames
{
	private final NylocasConfig config;
	private final BooleanSupplier running;
	private final Supplier<EventPanel> panel;
	private final Supplier<EventBoardClient> board;
	private final Consumer<String> chat;
	private final LongPredicate announced;
	private boolean missingTileRetried;

	WebsocketFrames(NylocasConfig config, BooleanSupplier running, Supplier<EventPanel> panel, Supplier<EventBoardClient> board, Consumer<String> chat, LongPredicate announced)
	{
		this.config = config;
		this.running = running;
		this.panel = panel;
		this.board = board;
		this.chat = chat;
		this.announced = announced;
	}

	void onFrame(EventWebsocket.Frame frame)
	{
		if (!running.getAsBoolean() || frame == null || frame.type == null)
		{
			return;
		}
		if ("progress".equals(frame.type))
		{
			applyProgress(frame);
			return;
		}
		if ("dropped".equals(frame.type))
		{
			if (announced.test(frame.echoId))
			{
				return;
			}
			String team = frame.teamName == null ? "" : frame.teamName;
			boolean own = ownTeam(frame.teamId, team);
			if (own && !config.ownTeamNotifications())
			{
				return;
			}
			if (!own && !config.enemyTeamNotifications())
			{
				return;
			}
			String player = frame.playerName == null ? "" : frame.playerName;
			chat.accept(NotificationText.drop(NotificationText.TEAM_DROP, team, player, itemLabel(frame), tileTitle(frame), accentColor(own), config.playerColor(), config.dropColor(), config.tileColor()));
			return;
		}
		if ("code".equals(frame.type))
		{
			EventBoardClient stored = board.get();
			if (stored != null)
			{
				stored.noteEventCode(frame.eventCode);
			}
			return;
		}
		if ("webhook".equals(frame.type))
		{
			EventBoardClient stored = board.get();
			if (stored != null)
			{
				stored.noteDiscordWebhook(frame.discordWebhookUrl);
			}
			return;
		}
		if ("standings".equals(frame.type))
		{
			EventBoardClient stored = board.get();
			if (stored != null)
			{
				stored.noteStandings(frame.ranks, frame.scores);
			}
			if (rankChanged(frame) && config.firstPlaceChanges())
			{
				chat.accept(rankLine(frame));
			}
			EventPanel current = panel.get();
			if (current != null)
			{
				current.showViewedStandings();
			}
		}
	}

	private void applyProgress(EventWebsocket.Frame frame)
	{
		boolean complete = Boolean.TRUE.equals(frame.complete);
		boolean own = ownTeam(frame.teamId, frame.teamName);
		if ("approve".equals(frame.action))
		{
			if (own && config.ownTeamNotifications() || !own && config.enemyTeamNotifications())
			{
				String team = own ? teamName() : (frame.teamName == null ? "" : frame.teamName);
				String player = frame.playerName == null ? "" : frame.playerName;
				String tile = tileTitle(frame);
				Color teamColor = accentColor(own);
				chat.accept(NotificationText.approved(NotificationText.APPROVED, team, player, tile, teamColor, config.playerColor(), config.tileColor()));
				if (complete)
				{
					chat.accept(NotificationText.approved(NotificationText.COMPLETED, team, "", tile, teamColor, config.playerColor(), config.tileColor()));
				}
			}
		}
		else if ("reject".equals(frame.action) || "delete".equals(frame.action))
		{
			if (own && config.ownTeamNotifications() || !own && config.enemyTeamNotifications())
			{
				chatReview(frame, own);
			}
		}
		EventBoardClient stored = board.get();
		boolean found = stored == null || stored.noteTeamProgress(frame.teamId, frame.tileId, frame.item, frame.approved, frame.pending, complete, frame.approvedBy, frame.pendingBy, frame.openRow, frame.points);
		if (!found)
		{
			refetchMissingTile();
		}
		else
		{
			missingTileRetried = false;
		}
		EventPanel current = panel.get();
		boolean viewing = current != null && frame.teamId != 0 && frame.teamId == current.viewedTeamId();
		if (viewing)
		{
			current.applyProgress(frame.tileId, frame.item, frame.approved, frame.pending, complete, frame.approvedBy, frame.pendingBy);
			if (frame.points != null)
			{
				current.showPoints(frame.points);
			}
			if (frame.openRow != null)
			{
				current.noteOpenRow(frame.openRow);
			}
		}
		if (own && stored != null)
		{
			stored.noteOwnProgress(frame.tileId, frame.item, frame.approved, frame.pending, complete, frame.approvedBy, frame.pendingBy);
		}
		if (own && current != null && frame.openRow != null && !viewing)
		{
			current.noteOwnOpenRow(frame.openRow);
		}
		if (current != null)
		{
			current.refreshTeamMenu();
		}
	}

	private void refetchMissingTile()
	{
		if (missingTileRetried)
		{
			return;
		}
		missingTileRetried = true;
		EventPanel current = panel.get();
		if (current != null)
		{
			current.refetchMissingTile();
		}
	}

	private void chatReview(EventWebsocket.Frame frame, boolean own)
	{
		String tile = tileTitle(frame);
		String team = own ? teamName() : (frame.teamName == null ? "" : frame.teamName);
		String player = frame.playerName == null ? "" : frame.playerName;
		Color teamColor = accentColor(own);
		if ("reject".equals(frame.action))
		{
			chat.accept(NotificationText.rejected(rejectionTemplate(frame.rejectionReason), team, player, tile, frame.rejectionReason, teamColor, config.playerColor(), config.tileColor(), config.rejectionColor()));
			return;
		}
		if ("delete".equals(frame.action))
		{
			chat.accept(NotificationText.deleted(NotificationText.DELETED, team, player, tile, teamColor, config.playerColor(), config.tileColor()));
		}
	}

	private String rankLine(EventWebsocket.Frame frame)
	{
		String leader = frame.leader;
		if (leader == null || leader.isEmpty())
		{
			return NotificationText.tied(tiedFirstNames(frame), teamName(), config.ownTeamColor(), config.enemyTeamColor());
		}
		boolean winner = Boolean.TRUE.equals(frame.winner);
		String template = winner ? NotificationText.RANK_WIN : NotificationText.RANK_LEAD;
		return NotificationText.rank(template, leader, accentColor(ownLeader(leader)));
	}

	private List<String> tiedFirstNames(EventWebsocket.Frame frame)
	{
		EventBoardClient stored = board.get();
		if (stored == null)
		{
			return List.of();
		}
		List<String> names = new ArrayList<>();
		if (frame.ranks != null && !frame.ranks.isEmpty())
		{
			for (EventWebsocket.TeamRank teamRank : frame.ranks)
			{
				if (teamRank == null || !"1st".equals(teamRank.rank))
				{
					continue;
				}
				addTiedName(names, stored.team(teamRank.teamId));
			}
		}
		else
		{
			for (EventTeam team : stored.teams())
			{
				if (team != null && "1st".equals(team.rank))
				{
					addTiedName(names, team);
				}
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	private static void addTiedName(List<String> names, EventTeam team)
	{
		if (team == null || team.name == null || team.name.isEmpty() || names.contains(team.name))
		{
			return;
		}
		names.add(team.name);
	}

	static boolean rankChanged(EventWebsocket.Frame frame)
	{
		if (frame == null)
		{
			return false;
		}
		if (frame.ranks != null)
		{
			return true;
		}
		if (frame.leader != null && !frame.leader.isEmpty())
		{
			return true;
		}
		return Boolean.TRUE.equals(frame.winner);
	}

	private String rejectionTemplate(String reason)
	{
		if (reason == null || Text.removeTags(reason).isEmpty())
		{
			return NotificationText.REJECTED;
		}
		return NotificationText.REJECTED_REASON;
	}

	private String tileTitle(EventWebsocket.Frame frame)
	{
		EventBoardClient stored = board.get();
		if (stored != null)
		{
			String storedTitle = stored.tileTitle(frame.teamId, frame.tileId);
			if (!storedTitle.isEmpty())
			{
				return storedTitle;
			}
		}
		EventPanel current = panel.get();
		if (current != null)
		{
			String local = current.tileTitle(frame.tileId);
			if (!local.isEmpty())
			{
				return local;
			}
		}
		if (frame.title != null && !frame.title.isEmpty())
		{
			return frame.title;
		}
		return "";
	}

	private String itemLabel(EventWebsocket.Frame frame)
	{
		EventPanel current = panel.get();
		if (current != null)
		{
			return current.itemLabel(frame.tileId, frame.item);
		}
		return TileText.catalogName(frame.item);
	}

	private Color accentColor(boolean own)
	{
		return own ? config.ownTeamColor() : config.enemyTeamColor();
	}

	private boolean ownLeader(String leader)
	{
		if (leader == null || leader.isEmpty())
		{
			return false;
		}
		EventBoardClient stored = board.get();
		if (stored == null)
		{
			return false;
		}
		String ours = stored.teamName();
		return ours != null && !ours.isEmpty() && ours.equals(leader);
	}

	private boolean ownTeam(long teamId, String teamName)
	{
		EventBoardClient stored = board.get();
		if (stored != null)
		{
			return stored.isOwnTeam(teamId, teamName);
		}
		String ours = teamName();
		if (teamName != null && !teamName.isEmpty() && !teamName.equals(ours))
		{
			return false;
		}
		return true;
	}

	private String teamName()
	{
		EventBoardClient stored = board.get();
		return stored == null || stored.teamName() == null ? "" : stored.teamName();
	}
}
