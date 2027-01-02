package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WarningMigrationTest
{
	@Test
	public void keepsConnectOnlyWhenConnectAndRealtimeWereBothOn()
	{
		assertTrue(WarningMigration.bothEnabled("true", "true"));
		assertFalse(WarningMigration.bothEnabled("false", "true"));
		assertFalse(WarningMigration.bothEnabled("true", "false"));
		assertFalse(WarningMigration.bothEnabled("false", "false"));
		assertFalse(WarningMigration.bothEnabled("true", null));
		assertFalse(WarningMigration.bothEnabled(null, "true"));
		assertFalse(WarningMigration.bothEnabled(null, null));
	}

	@Test
	public void keepsAutoSubmitOnlyWhenAutoSubmitAndDiscordWereBothOn()
	{
		assertTrue(WarningMigration.bothEnabled("true", "true"));
		assertFalse(WarningMigration.bothEnabled("true", "false"));
		assertFalse(WarningMigration.bothEnabled("false", "true"));
		assertFalse(WarningMigration.bothEnabled("false", "false"));
		assertFalse(WarningMigration.bothEnabled("true", null));
		assertFalse(WarningMigration.bothEnabled(null, "true"));
	}
}
