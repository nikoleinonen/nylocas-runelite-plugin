package com.nylocas;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CompletionCount
{
	// How long a kill or completion count from chat can still be attached to a drop.
	private static final long MAX_AGE_MS = 3 * 60 * 1000L;

	private static final Pattern KILL = Pattern.compile("Your (.+) kill count is: ([\\d,]+)\\b");
	private static final Pattern SUCCESS = Pattern.compile("Your (.+) success count is: ([\\d,]+)\\b");
	private static final Pattern COMPLETED = Pattern.compile("Your completed (.+) count is: ([\\d,]+)\\b");
	private static final Pattern COMPLETION = Pattern.compile("Your (.+) completion count is: ([\\d,]+)\\b");
	private static final Pattern CHEST = Pattern.compile("Your (Lunar Chest|Barrows chest) count is: ([\\d,]+)\\b");
	private static final Pattern DEEP_DELVES = Pattern.compile("Deep delves completed: ([\\d,]+)\\b");
	private static final String DOOM = "Doom of Mokhaiotl";

	final String name;
	final int count;

	private CompletionCount(String name, int count)
	{
		this.name = name;
		this.count = count;
	}

	static boolean isRecent(long seenAt)
	{
		return System.currentTimeMillis() - seenAt <= MAX_AGE_MS;
	}

	static CompletionCount parse(String message)
	{
		CompletionCount kill = parseKill(message);
		if (kill != null)
		{
			return kill;
		}
		CompletionCount success = parseSuccess(message);
		if (success != null)
		{
			return success;
		}
		CompletionCount completed = parseCompleted(message);
		if (completed != null)
		{
			return completed;
		}
		CompletionCount completion = parseCompletion(message);
		if (completion != null)
		{
			return completion;
		}
		CompletionCount chest = parseChest(message);
		if (chest != null)
		{
			return chest;
		}
		return parseDeepDelves(message);
	}

	static CompletionCount parseKill(String message)
	{
		return match(KILL, message);
	}

	static CompletionCount parseSuccess(String message)
	{
		return match(SUCCESS, message);
	}

	static CompletionCount parseCompleted(String message)
	{
		return match(COMPLETED, message);
	}

	static CompletionCount parseCompletion(String message)
	{
		return match(COMPLETION, message);
	}

	static CompletionCount parseChest(String message)
	{
		return match(CHEST, message);
	}

	static CompletionCount parseDeepDelves(String message)
	{
		if (message == null)
		{
			return null;
		}
		Matcher matcher = DEEP_DELVES.matcher(message);
		if (!matcher.find())
		{
			return null;
		}
		int count;
		try
		{
			count = Integer.parseInt(matcher.group(1).replace(",", ""));
		}
		catch (NumberFormatException ex)
		{
			return null;
		}
		if (count < 1)
		{
			return null;
		}
		return new CompletionCount(DOOM, count);
	}

	static String chatNameForLoot(String lootName)
	{
		if (lootName == null)
		{
			return null;
		}
		if ("Dusk".equals(lootName))
		{
			return "Grotesque Guardians";
		}
		if ("Fortis Colosseum".equals(lootName))
		{
			return "Sol Heredit";
		}
		if ("Barrows".equals(lootName))
		{
			return "Barrows chest";
		}
		if ("Unsired".equals(lootName))
		{
			return "Abyssal Sire";
		}
		if ("Crystalline Hunllef".equals(lootName))
		{
			return "Gauntlet";
		}
		if ("Corrupted Hunllef".equals(lootName))
		{
			return "Corrupted Gauntlet";
		}
		if ("The Nightmare".equals(lootName))
		{
			return "Nightmare";
		}
		if ("The Leviathan".equals(lootName))
		{
			return "Leviathan";
		}
		if ("The Whisperer".equals(lootName))
		{
			return "Whisperer";
		}
		if ("The Hueycoatl".equals(lootName))
		{
			return "Hueycoatl";
		}
		if ("Branda the Fire Queen".equals(lootName) || "Eldric the Ice King".equals(lootName))
		{
			return "Royal Titans";
		}
		return lootName;
	}

	private static CompletionCount match(Pattern pattern, String message)
	{
		if (message == null)
		{
			return null;
		}
		Matcher matcher = pattern.matcher(message);
		if (!matcher.find())
		{
			return null;
		}
		String name = matcher.group(1).trim();
		if (name.isEmpty())
		{
			return null;
		}
		int count;
		try
		{
			count = Integer.parseInt(matcher.group(2).replace(",", ""));
		}
		catch (NumberFormatException ex)
		{
			return null;
		}
		if (count < 1)
		{
			return null;
		}
		return new CompletionCount(name, count);
	}
}
