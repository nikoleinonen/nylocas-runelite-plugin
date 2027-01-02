package com.nylocas;

final class LegacyTeamKey
{
	private LegacyTeamKey()
	{
	}

	static boolean shouldCopy(String teamKey, String pluginKey)
	{
		if (pluginKey != null || teamKey == null)
		{
			return false;
		}
		return teamKey.trim().startsWith("plugin_key_");
	}

	static String copiedPluginKey(String teamKey)
	{
		return teamKey == null ? "" : teamKey.trim();
	}
}
