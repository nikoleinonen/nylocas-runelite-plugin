package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NotificationMigrationTest
{
	@Test
	public void skipsWhenNoOldKeysRemain()
	{
		assertFalse(NotificationMigration.foundOld());
		assertFalse(NotificationMigration.foundOld((String[]) null));
		assertFalse(NotificationMigration.foundOld(null, null, null));
	}

	@Test
	public void copiesWhenOldKeysAreStillPresent()
	{
		assertTrue(NotificationMigration.foundOld("true", null, null));
		assertTrue(NotificationMigration.foundOld("false", "false", "false"));
		assertTrue(NotificationMigration.combinedEnabled("true", "false", "false"));
		assertTrue(NotificationMigration.combinedEnabled("false", "true", null));
		assertFalse(NotificationMigration.combinedEnabled("false", "false", "false"));
		assertFalse(NotificationMigration.combinedEnabled((String[]) null));
	}

	@Test
	public void copiesFirstPlaceFromReceiveRank()
	{
		assertTrue(NotificationMigration.firstPlaceChanges("true"));
		assertFalse(NotificationMigration.firstPlaceChanges("false"));
		assertFalse(NotificationMigration.firstPlaceChanges(null));
	}
}
