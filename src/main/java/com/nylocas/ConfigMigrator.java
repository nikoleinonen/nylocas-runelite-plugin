package com.nylocas;

import net.runelite.client.config.ConfigManager;

final class ConfigMigrator
{
	private static final String TEAM_KEY = "teamKey";
	private static final String CONNECT_WEBSOCKET = "connectWebsocket";
	private static final String SEND_DISCORD = "sendDiscord";
	private static final String SUBMIT_PROOFS = "submitProofs";
	private static final String RECEIVE_RANK = "receiveRank";
	private static final String[] OWN_TEAM_OLD_KEYS = {
		"eventDrop",
		"receiveOwn",
		"receiveOwnRejections"
	};
	private static final String[] ENEMY_TEAM_OLD_KEYS = {
		"enemyEventDrop",
		"receiveEnemy",
		"receiveEnemyRejections"
	};
	private static final String[] UNUSED_KEYS = {
		CONNECT_WEBSOCKET,
		SEND_DISCORD,
		"hidePrivateMessages",
		"openChat",
		"eventCode"
	};
	private static final String[] LEGACY_KEYS = {
		TEAM_KEY,
		CONNECT_WEBSOCKET,
		SEND_DISCORD,
		"hidePrivateMessages",
		"openChat",
		"eventCode",
		RECEIVE_RANK,
		"eventDrop",
		"receiveOwn",
		"receiveOwnRejections",
		"enemyEventDrop",
		"receiveEnemy",
		"receiveEnemyRejections"
	};

	private final Store store;

	ConfigMigrator(ConfigManager configManager)
	{
		this(new ManagerStore(configManager));
	}

	ConfigMigrator(Store store)
	{
		this.store = store;
	}

	void migrate()
	{
		migrateWarningSettings();
		dropLegacyTeamKey();
		migrateTeamNotifications();
		migrateFirstPlaceChanges();
		unsetUnusedConfig();
	}

	private void migrateWarningSettings()
	{
		if (!hasLegacyConfig())
		{
			return;
		}
		migrateConnect();
		migrateAutoSubmit();
	}

	private boolean hasLegacyConfig()
	{
		for (String key : LEGACY_KEYS)
		{
			if (get(key) != null)
			{
				return true;
			}
		}
		return false;
	}

	private void migrateConnect()
	{
		if (bothEnabled(get(NylocasConfig.CONNECT), get(CONNECT_WEBSOCKET)))
		{
			set(NylocasConfig.CONNECT, true);
			return;
		}
		unset(NylocasConfig.CONNECT);
	}

	private void migrateAutoSubmit()
	{
		if (bothEnabled(get(SUBMIT_PROOFS), get(SEND_DISCORD)))
		{
			set(SUBMIT_PROOFS, true);
			return;
		}
		unset(SUBMIT_PROOFS);
	}

	private void dropLegacyTeamKey()
	{
		String teamKey = get(TEAM_KEY);
		if (teamKey == null)
		{
			return;
		}
		if (shouldCopyTeamKey(teamKey, get(NylocasConfig.PLUGIN_KEY)))
		{
			set(NylocasConfig.PLUGIN_KEY, copiedPluginKey(teamKey));
		}
		unset(TEAM_KEY);
	}

	private void migrateTeamNotifications()
	{
		migrateTeamNotifications(NylocasConfig.OWN_TEAM_NOTIFICATIONS, OWN_TEAM_OLD_KEYS);
		migrateTeamNotifications(NylocasConfig.ENEMY_TEAM_NOTIFICATIONS, ENEMY_TEAM_OLD_KEYS);
	}

	private void migrateTeamNotifications(String newKey, String[] oldKeys)
	{
		String[] oldValues = new String[oldKeys.length];
		for (int i = 0; i < oldKeys.length; i++)
		{
			oldValues[i] = get(oldKeys[i]);
		}
		if (!foundOld(oldValues))
		{
			return;
		}
		set(newKey, combinedEnabled(oldValues));
		for (String oldKey : oldKeys)
		{
			unset(oldKey);
		}
	}

	private void migrateFirstPlaceChanges()
	{
		String value = get(RECEIVE_RANK);
		if (value == null)
		{
			return;
		}
		set(NylocasConfig.FIRST_PLACE_CHANGES, firstPlaceChanges(value));
		unset(RECEIVE_RANK);
	}

	private void unsetUnusedConfig()
	{
		for (String key : UNUSED_KEYS)
		{
			if (get(key) != null)
			{
				unset(key);
			}
		}
	}

	private String get(String key)
	{
		return store.get(key);
	}

	private void set(String key, Object value)
	{
		store.set(key, value);
	}

	private void unset(String key)
	{
		store.unset(key);
	}

	interface Store
	{
		String get(String key);

		void set(String key, Object value);

		void unset(String key);
	}

	private static final class ManagerStore implements Store
	{
		private final ConfigManager configManager;

		private ManagerStore(ConfigManager configManager)
		{
			this.configManager = configManager;
		}

		@Override
		public String get(String key)
		{
			return configManager.getConfiguration(NylocasConfig.GROUP, key);
		}

		@Override
		public void set(String key, Object value)
		{
			configManager.setConfiguration(NylocasConfig.GROUP, key, value);
		}

		@Override
		public void unset(String key)
		{
			configManager.unsetConfiguration(NylocasConfig.GROUP, key);
		}
	}

	private static boolean bothEnabled(String first, String second)
	{
		return Boolean.parseBoolean(first) && Boolean.parseBoolean(second);
	}

	private static boolean shouldCopyTeamKey(String teamKey, String pluginKey)
	{
		if (pluginKey != null || teamKey == null)
		{
			return false;
		}
		return teamKey.trim().startsWith("plugin_key_");
	}

	private static String copiedPluginKey(String teamKey)
	{
		return teamKey == null ? "" : teamKey.trim();
	}

	private static boolean foundOld(String... oldValues)
	{
		if (oldValues == null)
		{
			return false;
		}
		for (String value : oldValues)
		{
			if (value != null)
			{
				return true;
			}
		}
		return false;
	}

	private static boolean combinedEnabled(String... oldValues)
	{
		if (oldValues == null)
		{
			return false;
		}
		for (String value : oldValues)
		{
			if (Boolean.parseBoolean(value))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean firstPlaceChanges(String receiveRank)
	{
		return Boolean.parseBoolean(receiveRank);
	}
}
