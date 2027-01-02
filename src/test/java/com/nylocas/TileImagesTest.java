package com.nylocas;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TileImagesTest
{
	@Test
	public void itemIcon()
	{
		EventTile tile = tile();
		tile.iconItem = "Twisted Bow";
		tile.items = List.of(item("bandos_hilt", 11832));

		assertEquals("https://cdn.nylocas.com/resources/icons/items/twisted_bow.png", TileImages.imageUrl(tile));
		assertEquals("https://cdn.nylocas.com/resources/icons/items/twisted_bow.png", TileImages.itemIconUrl(tile));
		assertFalse(TileImages.covers(tile));
		assertEquals(Integer.valueOf(11832), TileImages.runeLiteId(tile));
	}

	@Test
	public void firstItem()
	{
		EventTile tile = tile();
		tile.items = List.of(item("crystal_weapon_seed", 4207));

		assertEquals("https://cdn.nylocas.com/resources/icons/items/crystal_weapon_seed.png", TileImages.imageUrl(tile));
		assertEquals(Integer.valueOf(4207), TileImages.runeLiteId(tile));
	}

	@Test
	public void chosenIcon()
	{
		EventTile tile = tile();
		tile.iconItem = "tzrek-jad";
		tile.items = List.of(item("fire_cape", 6570));

		assertEquals("https://cdn.nylocas.com/resources/icons/items/tzrek-jad.png", TileImages.imageUrl(tile));
		assertEquals(Integer.valueOf(6570), TileImages.runeLiteId(tile));
	}

	@Test
	public void quotedIconName()
	{
		EventTile tile = tile();
		tile.iconItem = "Verac's helm";
		tile.items = List.of(item("veracs_helm", 4753));

		assertEquals("https://cdn.nylocas.com/resources/icons/items/veracs_helm.png", TileImages.imageUrl(tile));
		assertEquals("https://cdn.nylocas.com/resources/icons/items/veracs_helm.png", TileImages.itemIconUrl(tile));
		assertEquals(Integer.valueOf(4753), TileImages.runeLiteId(tile));
	}

	@Test
	public void runeLiteIdMatchesNormalizedIconName()
	{
		EventTile tile = tile();
		tile.iconItem = "Twisted Bow";
		tile.items = List.of(item("bandos_hilt", 11832), item("twisted_bow", 20997));

		assertEquals("https://cdn.nylocas.com/resources/icons/items/twisted_bow.png", TileImages.imageUrl(tile));
		assertEquals(Integer.valueOf(20997), TileImages.runeLiteId(tile));
	}

	@Test
	public void tileImage()
	{
		EventTile tile = tile();
		tile.imageUrl = "https://media.nylocas.com/tiles/abc_DEF-123.png";
		tile.imageFit = "tile";
		tile.iconCount = 5;
		tile.items = List.of(item("twisted_bow", 20997));

		assertTrue(TileImages.covers(tile));
		assertEquals(tile.imageUrl, TileImages.imageUrl(tile));
		assertNull(TileImages.count(tile));
		assertEquals("https://cdn.nylocas.com/resources/icons/items/twisted_bow.png", TileImages.itemIconUrl(tile));
	}

	@Test
	public void customIcon()
	{
		EventTile tile = tile();
		tile.imageUrl = "https://media.nylocas.com/tiles/abc.gif";
		tile.imageFit = "icon";
		tile.iconCount = 100500;

		assertTrue(TileImages.customIcon(tile));
		assertFalse(TileImages.covers(tile));
		assertEquals(tile.imageUrl, TileImages.imageUrl(tile));
		assertEquals(Integer.valueOf(100500), TileImages.count(tile));
		assertEquals("100K", TileImages.formatCount(100500));
		assertEquals(PanelColors.STACK_COUNT_FROM_100K, TileImages.countColor(100500));
	}

	@Test
	public void imageUrl()
	{
		EventTile tile = tile();
		tile.imageUrl = "https://example.com/tiles/abc.png";
		tile.imageFit = "tile";
		tile.items = List.of(item("bones", 526));

		assertFalse(TileImages.allowed(tile.imageUrl));
		assertEquals("https://cdn.nylocas.com/resources/icons/items/bones.png", TileImages.imageUrl(tile));
		assertFalse(TileImages.allowed("http://cdn.nylocas.com/resources/icons/items/bones.png"));
		assertTrue(TileImages.allowed("https://cdn.nylocas.com/resources/icons/items/bones.png"));
		assertTrue(TileImages.allowed("https://media.nylocas.com/tiles/abc.webp"));
		assertTrue(TileImages.allowed("https://media.nylocas.com/tiles/abc.gif"));
	}

	@Test
	public void countFormat()
	{
		assertEquals("99999", TileImages.formatCount(99_999));
		assertEquals("100K", TileImages.formatCount(100_000));
		assertEquals("9999K", TileImages.formatCount(9_999_999));
		assertEquals("10M", TileImages.formatCount(10_000_000));
		assertEquals(PanelColors.STACK_COUNT_UNDER_100K, TileImages.countColor(99_999));
		assertEquals(PanelColors.STACK_COUNT_FROM_10M, TileImages.countColor(10_000_000));
	}

	private static EventTile tile()
	{
		EventTile tile = new EventTile();
		tile.id = 4;
		return tile;
	}

	private static EventItem item(String key, int id)
	{
		EventItem item = new EventItem();
		item.key = key;
		item.runeliteIds = List.of(id);
		return item;
	}
}
