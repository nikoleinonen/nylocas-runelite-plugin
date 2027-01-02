package com.nylocas;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ConfigMigratorTest
{
	@Test
	public void keepsConnectOnlyWhenConnectAndWebsocketWereBothOn()
	{
		MemoryStore bothOn = store(
			NylocasConfig.CONNECT, "true",
			"connectWebsocket", "true");
		migrate(bothOn);
		assertEquals("true", bothOn.get(NylocasConfig.CONNECT));
		assertNull(bothOn.get("connectWebsocket"));

		MemoryStore websocketOff = store(
			NylocasConfig.CONNECT, "true",
			"connectWebsocket", "false");
		migrate(websocketOff);
		assertNull(websocketOff.get(NylocasConfig.CONNECT));

		MemoryStore connectOff = store(
			NylocasConfig.CONNECT, "false",
			"connectWebsocket", "true");
		migrate(connectOff);
		assertNull(connectOff.get(NylocasConfig.CONNECT));
	}

	@Test
	public void keepsAutoSubmitOnlyWhenAutoSubmitAndDiscordWereBothOn()
	{
		MemoryStore bothOn = store(
			"submitProofs", "true",
			"sendDiscord", "true");
		migrate(bothOn);
		assertEquals("true", bothOn.get("submitProofs"));
		assertNull(bothOn.get("sendDiscord"));

		MemoryStore discordOff = store(
			"submitProofs", "true",
			"sendDiscord", "false");
		migrate(discordOff);
		assertNull(discordOff.get("submitProofs"));
	}

	@Test
	public void skipsWarningMigrationWhenNoLegacyKeysRemain()
	{
		MemoryStore store = store(NylocasConfig.CONNECT, "true", "submitProofs", "true");
		migrate(store);
		assertEquals("true", store.get(NylocasConfig.CONNECT));
		assertEquals("true", store.get("submitProofs"));
	}

	@Test
	public void dropsOldTeamKeys()
	{
		MemoryStore store = store("teamKey", "team_key_abc");
		migrate(store);
		assertNull(store.get("teamKey"));
		assertNull(store.get(NylocasConfig.PLUGIN_KEY));
	}

	@Test
	public void copiesPluginKeyOnlyWhenNewFieldIsEmpty()
	{
		MemoryStore empty = store("teamKey", "  plugin_key_abc  ");
		migrate(empty);
		assertEquals("plugin_key_abc", empty.get(NylocasConfig.PLUGIN_KEY));
		assertNull(empty.get("teamKey"));

		MemoryStore kept = store(
			"teamKey", "plugin_key_abc",
			NylocasConfig.PLUGIN_KEY, "plugin_key_kept");
		migrate(kept);
		assertEquals("plugin_key_kept", kept.get(NylocasConfig.PLUGIN_KEY));
		assertNull(kept.get("teamKey"));
	}

	@Test
	public void skipsNotificationCopyWhenNoOldKeysRemain()
	{
		MemoryStore store = store(NylocasConfig.OWN_TEAM_NOTIFICATIONS, "true");
		migrate(store);
		assertEquals("true", store.get(NylocasConfig.OWN_TEAM_NOTIFICATIONS));
		assertNull(store.get(NylocasConfig.ENEMY_TEAM_NOTIFICATIONS));
	}

	@Test
	public void copiesNotificationsWhenOldKeysAreStillPresent()
	{
		MemoryStore store = store(
			"eventDrop", "true",
			"receiveOwn", "false",
			"receiveOwnRejections", "false",
			"enemyEventDrop", "false",
			"receiveEnemy", "false",
			"receiveEnemyRejections", "false");
		migrate(store);
		assertEquals("true", store.get(NylocasConfig.OWN_TEAM_NOTIFICATIONS));
		assertEquals("false", store.get(NylocasConfig.ENEMY_TEAM_NOTIFICATIONS));
		assertNull(store.get("eventDrop"));
		assertNull(store.get("receiveOwn"));
		assertNull(store.get("receiveOwnRejections"));
		assertNull(store.get("enemyEventDrop"));
		assertNull(store.get("receiveEnemy"));
		assertNull(store.get("receiveEnemyRejections"));
	}

	@Test
	public void copiesFirstPlaceFromReceiveRank()
	{
		MemoryStore enabled = store("receiveRank", "true");
		migrate(enabled);
		assertEquals("true", enabled.get(NylocasConfig.FIRST_PLACE_CHANGES));
		assertNull(enabled.get("receiveRank"));

		MemoryStore disabled = store("receiveRank", "false");
		migrate(disabled);
		assertEquals("false", disabled.get(NylocasConfig.FIRST_PLACE_CHANGES));
		assertNull(disabled.get("receiveRank"));
	}

	@Test
	public void dropsUnusedLegacyKeys()
	{
		MemoryStore store = store(
			"hidePrivateMessages", "true",
			"openChat", "true",
			"eventCode", "Banana5");
		migrate(store);
		assertNull(store.get("hidePrivateMessages"));
		assertNull(store.get("openChat"));
		assertNull(store.get("eventCode"));
	}

	private static void migrate(MemoryStore store)
	{
		new ConfigMigrator(store).migrate();
	}

	private static MemoryStore store(String... pairs)
	{
		MemoryStore store = new MemoryStore();
		for (int i = 0; i < pairs.length; i += 2)
		{
			store.set(pairs[i], pairs[i + 1]);
		}
		return store;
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
