package com.blockfinder.config;

/** One searchable block. Stored in the config file as-is. */
public class BlockEntry {
	public String id;
	public int color; // ARGB
	public boolean enabled;
	public boolean custom;

	public BlockEntry(String id, int color, boolean enabled, boolean custom) {
		this.id = id;
		this.color = color;
		this.enabled = enabled;
		this.custom = custom;
	}
}
