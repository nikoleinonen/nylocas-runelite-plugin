package com.nylocas;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ConfigMigratorTest
{
	@Test
	public void keepsConnectOnlyWhenConnectAndWebsocketWereBothOn()
	{
		assertTrue(ConfigMigrator.bothEnabled("true", "true"));
		assertFalse(ConfigMigrator.bothEnabled("false", "true"));
		assertFalse(ConfigMigrator.bothEnabled("true", "false"));
		assertFalse(ConfigMigrator.bothEnabled("false", "false"));
		assertFalse(ConfigMigrator.bothEnabled("true", null));
		assertFalse(ConfigMigrator.bothEnabled(null, "true"));
		assertFalse(ConfigMigrator.bothEnabled(null, null));
	}

	@Test
	public void keepsAutoSubmitOnlyWhenAutoSubmitAndDiscordWereBothOn()
	{
		assertTrue(ConfigMigrator.bothEnabled("true", "true"));
		assertFalse(ConfigMigrator.bothEnabled("true", "false"));
		assertFalse(ConfigMigrator.bothEnabled("false", "true"));
		assertFalse(ConfigMigrator.bothEnabled("false", "false"));
		assertFalse(ConfigMigrator.bothEnabled("true", null));
		assertFalse(ConfigMigrator.bothEnabled(null, "true"));
	}

	@Test
	public void dropsOldTeamKeys()
	{
		MemoryStore store = new MemoryStore();
		store.set("teamKey", "team_key_abc");

		new ConfigMigrator(store).migrate();

		assertNull(store.get("teamKey"));
		assertNull(store.get(NylocasConfig.PLUGIN_KEY));
		assertFalse(ConfigMigrator.shouldCopyTeamKey(null, null));
		assertFalse(ConfigMigrator.shouldCopyTeamKey("team_key_abc", null));
		assertFalse(ConfigMigrator.shouldCopyTeamKey("  team_key_abc  ", null));
		assertFalse(ConfigMigrator.shouldCopyTeamKey("", null));
	}

	@Test
	public void copiesPluginKeyOnlyWhenNewFieldIsEmpty()
	{
		assertTrue(ConfigMigrator.shouldCopyTeamKey("plugin_key_abc", null));
		assertTrue(ConfigMigrator.shouldCopyTeamKey("  plugin_key_abc  ", null));
		assertFalse(ConfigMigrator.shouldCopyTeamKey("plugin_key_abc", "plugin_key_kept"));
		assertEquals("plugin_key_abc", ConfigMigrator.copiedPluginKey("  plugin_key_abc  "));
	}

	@Test
	public void skipsNotificationCopyWhenNoOldKeysRemain()
	{
		assertFalse(ConfigMigrator.foundOld());
		assertFalse(ConfigMigrator.foundOld((String[]) null));
		assertFalse(ConfigMigrator.foundOld(null, null, null));
	}

	@Test
	public void copiesNotificationsWhenOldKeysAreStillPresent()
	{
		assertTrue(ConfigMigrator.foundOld("true", null, null));
		assertTrue(ConfigMigrator.foundOld("false", "false", "false"));
		assertTrue(ConfigMigrator.combinedEnabled("true", "false", "false"));
		assertTrue(ConfigMigrator.combinedEnabled("false", "true", null));
		assertFalse(ConfigMigrator.combinedEnabled("false", "false", "false"));
		assertFalse(ConfigMigrator.combinedEnabled((String[]) null));
	}

	@Test
	public void copiesFirstPlaceFromReceiveRank()
	{
		assertTrue(ConfigMigrator.firstPlaceChanges("true"));
		assertFalse(ConfigMigrator.firstPlaceChanges("false"));
		assertFalse(ConfigMigrator.firstPlaceChanges(null));
	}

	private static final class MemoryStore implements ConfigMigrator.Store
	{
		private final Map<String, String> values = new HashMap<>();

		@Override
		public String get(String key)
		{
			return values.get(key);
		}

		@Override
		public void set(String key, Object value)
		{
			values.put(key, String.valueOf(value));
		}

		@Override
		public void unset(String key)
		{
			values.remove(key);
		}
	}
}
