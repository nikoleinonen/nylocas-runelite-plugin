package com.nylocas;

import net.runelite.api.gameval.ItemID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class WaveCapeTest
{
	@Test
	public void readsFightCavesAndInferno()
	{
		assertEquals("TzTok-Jad", WaveCape.fromKillCount("Your TzTok-Jad kill count is: 46"));
		assertEquals("TzKal-Zuk", WaveCape.fromKillCount("Your TzKal-Zuk kill count is: 1,024."));
	}

	@Test
	public void ignoresOtherCounts()
	{
		assertNull(WaveCape.fromKillCount("Your Zulrah kill count is: 50."));
		assertNull(WaveCape.fromKillCount("Your completed Chambers of Xeric count is: 12."));
		assertNull(WaveCape.fromKillCount("Completed allowed source: TzTok-Jad, item: Fire Cape"));
		assertNull(WaveCape.fromKillCount(null));
	}

	@Test
	public void capeIds()
	{
		assertEquals(Integer.valueOf(ItemID.TZHAAR_CAPE_FIRE), WaveCape.capeId("TzTok-Jad"));
		assertEquals(Integer.valueOf(ItemID.INFERNAL_CAPE), WaveCape.capeId("TzKal-Zuk"));
		assertNull(WaveCape.capeId("Zulrah"));
		assertNull(WaveCape.capeId(null));
	}

	@Test
	public void recentWindow()
	{
		long now = System.currentTimeMillis();
		assertTrue(WaveCape.isRecent(now));
		assertTrue(WaveCape.isRecent(now - 59_000L));
		assertFalse(WaveCape.isRecent(now - 61_000L));
	}
}
