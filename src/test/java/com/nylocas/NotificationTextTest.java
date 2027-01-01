package com.nylocas;

import java.awt.Color;
import java.util.List;
import net.runelite.client.util.ColorUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NotificationTextTest
{
	private static final Color OWN = new Color(0x3DDC97);
	private static final Color ENEMY = new Color(0xFF6B6B);
	private static final Color DROP = new Color(0x10B981);
	private static final Color TILE = new Color(0x38BDF8);
	private static final Color PLAYER = new Color(0x1D78A3);
	private static final Color REASON = new Color(0xC47A11);

	@Test
	public void writesEventDropLines()
	{
		String drop = ColorUtil.wrapWithColorTag("Bandos hilt", DROP);
		String tile = ColorUtil.wrapWithColorTag("Bandos", TILE);
		String own = ColorUtil.wrapWithColorTag("Blue", OWN);
		assertEquals("You received " + drop + " for the " + tile + " tile", NotificationText.drop(NotificationText.OWN_DROP, "Blue", "", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
		assertEquals("You received " + drop + " for the " + tile + " tile (automatically submitted)", NotificationText.drop(NotificationText.OWN_DROP_SUBMITTED, "Blue", "", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
		assertEquals(own + " found " + drop, NotificationText.drop("{team} found {drop}", "Blue", "", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
		String enemy = ColorUtil.wrapWithColorTag("Red", ENEMY);
		String player = ColorUtil.wrapWithColorTag("Zezima", PLAYER);
		assertEquals(enemy + ": " + player + " received " + drop + " for the " + tile + " tile", NotificationText.drop(NotificationText.TEAM_DROP, "Red", "Zezima", "Bandos hilt", "Bandos", ENEMY, PLAYER, DROP, TILE));
		assertEquals(own + ": " + player + " received " + drop + " for the " + tile + " tile", NotificationText.drop(NotificationText.TEAM_DROP, "Blue", "Zezima", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
	}

	@Test
	public void writesApprovalLines()
	{
		String team = ColorUtil.wrapWithColorTag("Blue", OWN);
		String player = ColorUtil.wrapWithColorTag("Zezima", PLAYER);
		String tile = ColorUtil.wrapWithColorTag("Bandos hilt", TILE);
		assertEquals(team + ": " + player + "'s submission for the " + tile + " tile was approved", NotificationText.approved(NotificationText.APPROVED, "Blue", "Zezima", "Bandos hilt", OWN, PLAYER, TILE));
		assertEquals(team + " completed the " + tile + " tile", NotificationText.approved(NotificationText.COMPLETED, "Blue", "", "Bandos hilt", OWN, PLAYER, TILE));
	}

	@Test
	public void writesReviewLines()
	{
		String team = ColorUtil.wrapWithColorTag("Blue", OWN);
		String player = ColorUtil.wrapWithColorTag("Zezima", PLAYER);
		String tile = ColorUtil.wrapWithColorTag("Dragon warhammer", TILE);
		String reason = ColorUtil.wrapWithColorTag("Wrong boss", REASON);
		assertEquals(team + ": " + player + "'s submission for the " + tile + " tile was rejected: " + reason, NotificationText.rejected(NotificationText.REJECTED_REASON, "Blue", "Zezima", "Dragon warhammer", "Wrong boss", OWN, PLAYER, TILE, REASON));
		assertEquals(team + ": " + player + "'s submission for the " + tile + " tile was rejected", NotificationText.rejected(NotificationText.REJECTED, "Blue", "Zezima", "Dragon warhammer", "", OWN, PLAYER, TILE, REASON));
		assertEquals(team + ": " + player + "'s submission for the " + tile + " tile was deleted", NotificationText.deleted(NotificationText.DELETED, "Blue", "Zezima", "Dragon warhammer", OWN, PLAYER, TILE));
	}

	@Test
	public void writesRankLines()
	{
		String leader = ColorUtil.wrapWithColorTag("Blue", OWN);
		assertEquals(leader + " took the lead!", NotificationText.rank(NotificationText.RANK_LEAD, "Blue", OWN));
		assertEquals(leader + " won the event! Congratulations!", NotificationText.rank(NotificationText.RANK_WIN, "Blue", OWN));
		assertEquals("First place is tied!", NotificationText.rank(NotificationText.RANK_TIE, null, OWN));
		String own = ColorUtil.wrapWithColorTag("Blue", OWN);
		String red = ColorUtil.wrapWithColorTag("Red", ENEMY);
		assertEquals(own + " and " + red + " are tied for first place!", NotificationText.tied(List.of("Blue", "Red"), "Blue", OWN, ENEMY));
		String green = ColorUtil.wrapWithColorTag("Green", ENEMY);
		assertEquals(own + ", " + green + " and " + red + " are tied for first place!", NotificationText.tied(List.of("Blue", "Green", "Red"), "Blue", OWN, ENEMY));
		assertEquals("First place is tied!", NotificationText.tied(List.of("Blue"), "Blue", OWN, ENEMY));
	}

	@Test
	public void stripsTags()
	{
		String leader = ColorUtil.wrapWithColorTag("Blue", ENEMY);
		assertEquals(leader + " took the lead!", NotificationText.rank("<col=ff0000>{team}</col> took the lead!", "Blue</col><col=ffffff>", ENEMY));
		String named = ColorUtil.wrapWithColorTag("{tile}", OWN);
		String drop = ColorUtil.wrapWithColorTag("Bandos hilt", DROP);
		String tile = ColorUtil.wrapWithColorTag("Bandos", TILE);
		String player = ColorUtil.wrapWithColorTag("Zezima", PLAYER);
		assertEquals(named + ": " + player + " received " + drop + " for the " + tile + " tile", NotificationText.drop(NotificationText.TEAM_DROP, "{tile}", "Zezima", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
	}

	@Test
	public void blankTemplate()
	{
		assertEquals("", NotificationText.rank("  ", "Blue", OWN));
		assertEquals("", NotificationText.rank(null, "Blue", OWN));
		assertEquals("Still {nope}", NotificationText.drop("Still {nope}", "Blue", "", "Bandos hilt", "Bandos", OWN, PLAYER, DROP, TILE));
	}
}
