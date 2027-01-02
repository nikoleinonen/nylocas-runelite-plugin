package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyTeamKeyTest
{
	@Test
	public void dropsOldTeamKeys()
	{
		assertFalse(LegacyTeamKey.shouldCopy(null, null));
		assertFalse(LegacyTeamKey.shouldCopy("team_key_abc", null));
		assertFalse(LegacyTeamKey.shouldCopy("  team_key_abc  ", null));
		assertFalse(LegacyTeamKey.shouldCopy("", null));
	}

	@Test
	public void copiesPluginKeyOnlyWhenNewFieldIsEmpty()
	{
		assertTrue(LegacyTeamKey.shouldCopy("plugin_key_abc", null));
		assertTrue(LegacyTeamKey.shouldCopy("  plugin_key_abc  ", null));
		assertFalse(LegacyTeamKey.shouldCopy("plugin_key_abc", "plugin_key_kept"));
		assertEquals("plugin_key_abc", LegacyTeamKey.copiedPluginKey("  plugin_key_abc  "));
	}
}
