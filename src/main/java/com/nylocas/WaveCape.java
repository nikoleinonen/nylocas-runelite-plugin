package com.nylocas;

import net.runelite.api.gameval.ItemID;

final class WaveCape
{
	static final String JAD = "TzTok-Jad";
	static final String ZUK = "TzKal-Zuk";
	// How long a cape submitted from the kill-count line is treated as already submitted.
	private static final long MAX_AGE_MS = 1 * 60 * 1000L;

	private WaveCape()
	{
	}

	static String fromKillCount(String message)
	{
		CompletionCount count = CompletionCount.parseKill(message);
		if (count == null)
		{
			return null;
		}
		if (JAD.equals(count.name) || ZUK.equals(count.name))
		{
			return count.name;
		}
		return null;
	}

	static Integer capeId(String sourceName)
	{
		if (JAD.equals(sourceName))
		{
			return ItemID.TZHAAR_CAPE_FIRE;
		}
		if (ZUK.equals(sourceName))
		{
			return ItemID.INFERNAL_CAPE;
		}
		return null;
	}

	static boolean isRecent(long seenAt)
	{
		return System.currentTimeMillis() - seenAt <= MAX_AGE_MS;
	}
}
