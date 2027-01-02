package com.nylocas;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ScreenshotFilesTest
{
	@Test
	public void pathCharacters()
	{
		assertEquals("Autumn Bingo 7", ScreenshotFiles.folderName("Autumn: Bingo 7"));
		assertEquals("event", ScreenshotFiles.folderName("   "));
		assertEquals("con_", ScreenshotFiles.folderName("con"));
	}

	@Test
	public void fileNameJoinsStampAndLabels()
	{
		assertEquals(
			"2026-10-18_18-00-00_123 Bandos hilt, Bandos.png",
			ScreenshotFiles.fileName("2026-10-18_18-00-00_123", List.of("Bandos hilt", "Bandos")));
	}

	@Test
	public void fileNameCleansLabelsAndFallsBack()
	{
		assertEquals(
			"shot Bandos hilt.png",
			ScreenshotFiles.fileName("shot", Arrays.asList("Bandos: hilt", "  ", null, "<>")));
		assertEquals("con_.png", ScreenshotFiles.fileName("con", null));
		assertEquals("screenshot.png", ScreenshotFiles.fileName("   ", List.of()));
		assertEquals("screenshot.png", ScreenshotFiles.fileName(null, null));
	}

	@Test
	public void fileNameTrimsLongNames()
	{
		String stamp = "a".repeat(181);
		assertEquals("a".repeat(180) + ".png", ScreenshotFiles.fileName(stamp, List.of()));
		assertEquals("a".repeat(179) + ".png", ScreenshotFiles.fileName("a".repeat(179) + " .", List.of("b")));
	}
}
