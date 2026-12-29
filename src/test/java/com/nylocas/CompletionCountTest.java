package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CompletionCountTest
{
	@Test
	public void readsKillAndChestCounts()
	{
		assertEquals("Grotesque Guardians", CompletionCount.parse("Your Grotesque Guardians kill count is: 975").name);
		assertEquals(975, CompletionCount.parse("Your Grotesque Guardians kill count is: 975").count);
		assertEquals("Sol Heredit", CompletionCount.parse("Your Sol Heredit kill count is: 12.").name);
		assertEquals(1863, CompletionCount.parse("Your Grotesque Guardians kill count is: 1,863.").count);
		assertEquals("Lunar Chest", CompletionCount.parse("Your Lunar Chest count is: 7").name);
		assertEquals(7, CompletionCount.parse("Your Lunar Chest count is: 7.").count);
		assertEquals("Barrows chest", CompletionCount.parse("Your Barrows chest count is: 1,024.").name);
		assertEquals(1024, CompletionCount.parse("Your Barrows chest count is: 1,024.").count);
		assertEquals("Zulrah", CompletionCount.parse("Your Zulrah kill count is: 50.").name);
		assertEquals("Chambers of Xeric", CompletionCount.parse("Your completed Chambers of Xeric count is: 12.").name);
		assertEquals("Gauntlet", CompletionCount.parse("Your Gauntlet completion count is: 12").name);
		assertEquals(12, CompletionCount.parse("Your Gauntlet completion count is: 12.").count);
		assertEquals("Corrupted Gauntlet", CompletionCount.parse("Your Corrupted Gauntlet completion count is: 4,729.").name);
		assertEquals(4729, CompletionCount.parse("Your Corrupted Gauntlet completion count is: 4,729.").count);
		assertEquals("Nightmare", CompletionCount.parse("Your Nightmare kill count is: 1,130.").name);
		assertEquals("Leviathan", CompletionCount.parse("Your Leviathan kill count is: 8.").name);
		assertEquals("Whisperer", CompletionCount.parse("Your Whisperer kill count is: 9.").name);
		assertEquals("Hueycoatl", CompletionCount.parse("Your Hueycoatl kill count is: 10.").name);
		assertEquals("Royal Titans", CompletionCount.parse("Your Royal Titans kill count is: 12.").name);
		assertEquals("Yama", CompletionCount.parse("Your Yama success count is: 227").name);
		assertEquals(227, CompletionCount.parse("Your Yama success count is: 227.").count);
		assertEquals("Abyssal Sire", CompletionCount.parse("Your Abyssal Sire kill count is: 439.").name);
		assertEquals("Phosani's Nightmare", CompletionCount.parse("Your Phosani's Nightmare kill count is: 12.").name);
		assertEquals("Doom of Mokhaiotl", CompletionCount.parse("Deep delves completed: 12").name);
		assertEquals(12, CompletionCount.parse("Deep delves completed: 12.").count);
		assertEquals(1024, CompletionCount.parse("Deep delves completed: 1,024.").count);
	}

	@Test
	public void ignoresOtherLines()
	{
		assertNull(CompletionCount.parse("Your Lunar Chest count is: 0"));
		assertNull(CompletionCount.parse("Search the chest nearby to retrieve your earned rewards!"));
		assertNull(CompletionCount.parse("Your Gauntlet completion count is: 0"));
		assertNull(CompletionCount.parse(null));
		assertNull(CompletionCount.parseKill("Your Lunar Chest count is: 7"));
		assertNull(CompletionCount.parseCompleted("Your Barrows chest count is: 4"));
		assertNull(CompletionCount.parseCompleted("Your Gauntlet completion count is: 12"));
		assertNull(CompletionCount.parseKill("Your Gauntlet completion count is: 12"));
		assertNull(CompletionCount.parseKill("Your Yama success count is: 227"));
		assertNull(CompletionCount.parse("Your Yama success count is: 0"));
		assertNull(CompletionCount.parse("Deep delves completed: 0"));
		assertNull(CompletionCount.parse("Delve level: 8 duration: 1:23"));
	}

	@Test
	public void mapsLootNamesToChatNames()
	{
		assertEquals("Grotesque Guardians", CompletionCount.chatNameForLoot("Dusk"));
		assertEquals("Sol Heredit", CompletionCount.chatNameForLoot("Fortis Colosseum"));
		assertEquals("Barrows chest", CompletionCount.chatNameForLoot("Barrows"));
		assertEquals("Lunar Chest", CompletionCount.chatNameForLoot("Lunar Chest"));
		assertEquals("Zulrah", CompletionCount.chatNameForLoot("Zulrah"));
		assertEquals("Gauntlet", CompletionCount.chatNameForLoot("Crystalline Hunllef"));
		assertEquals("Corrupted Gauntlet", CompletionCount.chatNameForLoot("Corrupted Hunllef"));
		assertEquals("Nightmare", CompletionCount.chatNameForLoot("The Nightmare"));
		assertEquals("Leviathan", CompletionCount.chatNameForLoot("The Leviathan"));
		assertEquals("Whisperer", CompletionCount.chatNameForLoot("The Whisperer"));
		assertEquals("Hueycoatl", CompletionCount.chatNameForLoot("The Hueycoatl"));
		assertEquals("Royal Titans", CompletionCount.chatNameForLoot("Branda the Fire Queen"));
		assertEquals("Royal Titans", CompletionCount.chatNameForLoot("Eldric the Ice King"));
		assertEquals("Abyssal Sire", CompletionCount.chatNameForLoot("Unsired"));
		assertEquals("Yama", CompletionCount.chatNameForLoot("Yama"));
		assertEquals("Phosani's Nightmare", CompletionCount.chatNameForLoot("Phosani's Nightmare"));
		assertEquals("Doom of Mokhaiotl", CompletionCount.chatNameForLoot("Doom of Mokhaiotl"));
		assertNull(CompletionCount.chatNameForLoot(null));
	}
}
