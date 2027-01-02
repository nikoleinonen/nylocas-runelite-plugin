package com.nylocas;

final class WarningMigration
{
	private WarningMigration()
	{
	}

	static boolean bothEnabled(String first, String second)
	{
		return Boolean.parseBoolean(first) && Boolean.parseBoolean(second);
	}
}
