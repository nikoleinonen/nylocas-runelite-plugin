package com.nylocas;

final class NotificationMigration
{
	private NotificationMigration()
	{
	}

	static boolean foundOld(String... oldValues)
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

	static boolean combinedEnabled(String... oldValues)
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

	static boolean firstPlaceChanges(String receiveRank)
	{
		return Boolean.parseBoolean(receiveRank);
	}
}
