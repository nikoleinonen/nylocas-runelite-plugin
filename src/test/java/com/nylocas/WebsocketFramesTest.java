package com.nylocas;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import okhttp3.OkHttpClient;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WebsocketFramesTest
{
	private static final String TILE = "Bandos";

	@Test
	public void ownApprovalChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = ownNotifications();
		frames(config, lines, id -> false).onFrame(progress("approve"));
		assertEquals(
			List.of(NotificationText.approved(NotificationText.APPROVED, "", "Zezima", TILE, config.ownTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void ownApprovalStaysQuietWhenDisabled()
	{
		List<String> lines = new ArrayList<>();
		frames(new NylocasConfig()
		{
		}, lines, id -> false).onFrame(progress("approve"));
		assertEquals(List.of(), lines);
	}

	@Test
	public void announcedDropIsSilent()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "dropped";
		frame.echoId = 9;
		frame.teamId = 4;
		frame.teamName = "Blue";
		frames(new NylocasConfig()
		{
		}, lines, id -> id == 9).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	@Test
	public void enemyDropUsesFrameTitle()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = enemyNotifications();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "dropped";
		frame.echoId = 3;
		frame.teamId = 5;
		frame.teamName = "Red";
		frame.playerName = "Zezima";
		frame.item = "bandos_hilt";
		frame.title = TILE;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.drop(NotificationText.TEAM_DROP, "Red", "Zezima", "Bandos hilt", TILE, config.enemyTeamColor(), config.playerColor(), config.dropColor(), config.tileColor())),
			lines);
	}

	@Test
	public void completingApprovalChatsTwoLines()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = ownNotifications();
		EventWebsocket.Frame frame = progress("approve");
		frame.complete = true;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(
				NotificationText.approved(NotificationText.APPROVED, "", "Zezima", TILE, config.ownTeamColor(), config.playerColor(), config.tileColor()),
				NotificationText.approved(NotificationText.COMPLETED, "", "", TILE, config.ownTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void enemyApprovalStaysQuietWhenDisabled()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = progress("approve");
		frame.teamName = "Red";
		frames(new NylocasConfig()
		{
		}, lines, id -> false).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	@Test
	public void enemyApprovalChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = enemyNotifications();
		EventWebsocket.Frame frame = progress("approve");
		frame.teamName = "Red";
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.approved(NotificationText.APPROVED, "Red", "Zezima", TILE, config.enemyTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void ownRejectionChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = ownNotifications();
		frames(config, lines, id -> false).onFrame(progress("reject"));
		assertEquals(
			List.of(NotificationText.rejected(NotificationText.REJECTED, "", "Zezima", TILE, "", config.ownTeamColor(), config.playerColor(), config.tileColor(), config.rejectionColor())),
			lines);
	}

	@Test
	public void ownRejectionWithReasonChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = ownNotifications();
		EventWebsocket.Frame frame = progress("reject");
		frame.rejectionReason = "Wrong boss";
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rejected(NotificationText.REJECTED_REASON, "", "Zezima", TILE, "Wrong boss", config.ownTeamColor(), config.playerColor(), config.tileColor(), config.rejectionColor())),
			lines);
	}

	@Test
	public void enemyRejectionChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = enemyNotifications();
		EventWebsocket.Frame frame = progress("reject");
		frame.teamName = "Red";
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rejected(NotificationText.REJECTED, "Red", "Zezima", TILE, "", config.enemyTeamColor(), config.playerColor(), config.tileColor(), config.rejectionColor())),
			lines);
	}

	@Test
	public void ownDeleteChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = ownNotifications();
		frames(config, lines, id -> false).onFrame(progress("delete"));
		assertEquals(
			List.of(NotificationText.deleted(NotificationText.DELETED, "", "Zezima", TILE, config.ownTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void codeFrameUpdatesTheStoredEventCode()
	{
		EventBoardClient board = board();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "code";
		frame.eventCode = " Banana5 ";
		frames(new NylocasConfig()
		{
		}, new ArrayList<>(), id -> false, board).onFrame(frame);
		assertEquals("Banana5", board.eventCode());
	}

	@Test
	public void webhookFrameUpdatesTheStoredWebhook()
	{
		EventBoardClient board = board();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "webhook";
		frame.discordWebhookUrl = " https://discord.com/api/webhooks/1/token ";
		frames(new NylocasConfig()
		{
		}, new ArrayList<>(), id -> false, board).onFrame(frame);
		assertEquals("https://discord.com/api/webhooks/1/token", board.discordWebhookUrl());
	}

	@Test
	public void scoreOnlyRankStaysQuiet()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.winner = false;
		frame.scores = List.of();
		frames(rankConfig(), lines, id -> false).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	@Test
	public void tiedLeadChatsWhenRanksArrive()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.winner = false;
		frame.ranks = List.of();
		frames(rankConfig(), lines, id -> false).onFrame(frame);
		assertEquals(List.of(NotificationText.RANK_TIE), lines);
	}

	@Test
	public void newLeaderChatsWhenRanksArrive()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = rankConfig();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.leader = "Blue";
		frame.winner = false;
		frame.ranks = List.of();
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rank(NotificationText.RANK_LEAD, "Blue", config.enemyTeamColor())),
			lines);
	}

	@Test
	public void winnerChatsWhenRanksArrive()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = rankConfig();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.leader = "Blue";
		frame.winner = true;
		frame.ranks = List.of();
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rank(NotificationText.RANK_WIN, "Blue", config.enemyTeamColor())),
			lines);
	}

	@Test
	public void ignoresFramesWhileStopped()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.leader = "Blue";
		new WebsocketFrames(rankConfig(), () -> false, () -> null, () -> null, lines::add, id -> false).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	private static EventWebsocket.Frame progress(String action)
	{
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = action;
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frame.title = TILE;
		return frame;
	}

	private static WebsocketFrames frames(NylocasConfig config, List<String> lines, LongPredicate announced)
	{
		return frames(config, lines, announced, null);
	}

	private static WebsocketFrames frames(NylocasConfig config, List<String> lines, LongPredicate announced, EventBoardClient board)
	{
		return new WebsocketFrames(config, () -> true, () -> null, () -> board, lines::add, announced);
	}

	private static EventBoardClient board()
	{
		return new EventBoardClient(new OkHttpClient(), new Gson(), null, null, () -> "Leiksa");
	}

	private static NylocasConfig ownNotifications()
	{
		return new NylocasConfig()
		{
			@Override
			public boolean ownTeamNotifications()
			{
				return true;
			}
		};
	}

	private static NylocasConfig enemyNotifications()
	{
		return new NylocasConfig()
		{
			@Override
			public boolean enemyTeamNotifications()
			{
				return true;
			}
		};
	}

	private static NylocasConfig rankConfig()
	{
		return new NylocasConfig()
		{
			@Override
			public boolean firstPlaceChanges()
			{
				return true;
			}
		};
	}
}
