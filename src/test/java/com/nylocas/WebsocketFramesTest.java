package com.nylocas;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WebsocketFramesTest
{
	@Test
	public void ownApprovalChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean ownTeamNotifications()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "approve";
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.approved(NotificationText.APPROVED, "", "Zezima", "", config.ownTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void ownApprovalStaysQuietWhenDisabled()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "approve";
		frames(new NylocasConfig()
		{
		}, lines, id -> false).onFrame(frame);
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
		NylocasConfig config = new NylocasConfig()
		{
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "dropped";
		frame.echoId = 3;
		frame.teamId = 5;
		frame.teamName = "Red";
		frame.playerName = "Zezima";
		frame.item = "bandos_hilt";
		frame.title = "Bandos";
		frames(new NylocasConfig()
		{
			@Override
			public boolean enemyTeamNotifications()
			{
				return true;
			}
		}, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.drop(NotificationText.TEAM_DROP, "Red", "Zezima", "Bandos hilt", "Bandos", config.enemyTeamColor(), config.playerColor(), config.dropColor(), config.tileColor())),
			lines);
	}

	@Test
	public void completingApprovalChatsTwoLines()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean ownTeamNotifications()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "approve";
		frame.complete = true;
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(
				NotificationText.approved(NotificationText.APPROVED, "", "Zezima", "", config.ownTeamColor(), config.playerColor(), config.tileColor()),
				NotificationText.approved(NotificationText.COMPLETED, "", "", "", config.ownTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void enemyApprovalStaysQuietWhenDisabled()
	{
		List<String> lines = new ArrayList<>();
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "approve";
		frame.teamName = "Red";
		frame.tileId = 4;
		frames(new NylocasConfig()
		{
		}, lines, id -> false).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	@Test
	public void enemyApprovalChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean enemyTeamNotifications()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "approve";
		frame.teamName = "Red";
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.approved(NotificationText.APPROVED, "Red", "Zezima", "", config.enemyTeamColor(), config.playerColor(), config.tileColor())),
			lines);
	}

	@Test
	public void ownRejectionChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean ownTeamNotifications()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "reject";
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rejected(NotificationText.REJECTED, "", "Zezima", "", "", config.ownTeamColor(), config.playerColor(), config.tileColor(), config.rejectionColor())),
			lines);
	}

	@Test
	public void enemyRejectionChatsWhenEnabled()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean enemyTeamNotifications()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "progress";
		frame.action = "reject";
		frame.teamName = "Red";
		frame.playerName = "Zezima";
		frame.tileId = 4;
		frames(config, lines, id -> false).onFrame(frame);
		assertEquals(
			List.of(NotificationText.rejected(NotificationText.REJECTED, "Red", "Zezima", "", "", config.enemyTeamColor(), config.playerColor(), config.tileColor(), config.rejectionColor())),
			lines);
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
	public void ignoresFramesWhileStopped()
	{
		List<String> lines = new ArrayList<>();
		NylocasConfig config = new NylocasConfig()
		{
			@Override
			public boolean firstPlaceChanges()
			{
				return true;
			}
		};
		EventWebsocket.Frame frame = new EventWebsocket.Frame();
		frame.type = "standings";
		frame.leader = "Blue";
		new WebsocketFrames(config, () -> false, () -> null, () -> null, lines::add, id -> false).onFrame(frame);
		assertEquals(List.of(), lines);
	}

	private static WebsocketFrames frames(NylocasConfig config, List<String> lines, LongPredicate announced)
	{
		return new WebsocketFrames(config, () -> true, () -> null, () -> null, lines::add, announced);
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
