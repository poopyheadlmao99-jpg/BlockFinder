package com.blockfinder.config;

import java.util.ArrayList;
import java.util.List;

/** All saved settings. Field initialisers are the defaults used by "Reset". */
public class BlockFinderConfig {
	public boolean active = true;
	public int radius = 64;              // blocks
	public int scanIntervalSeconds = 3;  // delay between full refreshes
	public int chunksPerTick = 4;        // scan budget
	public int maxHighlights = 300;      // nearest N boxes are drawn
	public int maxLabels = 40;           // nearest N of those get text
	public boolean showDistance = true;
	public boolean showCoordinates = true;
	public boolean throughWalls = true;
	public List<BlockEntry> blocks = defaultBlocks();

	private static List<BlockEntry> defaultBlocks() {
		List<BlockEntry> list = new ArrayList<>();
		add(list, "ancient_debris", 0xFFB5651D, true);
		add(list, "chest", 0xFFFFB300, true);
		add(list, "trapped_chest", 0xFFFF5252, true);
		add(list, "hopper", 0xFF9E9E9E, false);
		add(list, "spawner", 0xFFB040FF, true);
		add(list, "diamond_ore", 0xFF33E0FF, true);
		add(list, "deepslate_diamond_ore", 0xFF00B8D4, true);
		add(list, "gold_ore", 0xFFFFEB3B, false);
		add(list, "deepslate_gold_ore", 0xFFFBC02D, false);
		add(list, "iron_ore", 0xFFE0B090, false);
		add(list, "deepslate_iron_ore", 0xFFBC8F6F, false);
		add(list, "emerald_ore", 0xFF00E676, false);
		add(list, "deepslate_emerald_ore", 0xFF00A854, false);
		return list;
	}

	private static void add(List<BlockEntry> list, String path, int color, boolean enabled) {
		list.add(new BlockEntry("minecraft:" + path, color, enabled, false));
	}
}
