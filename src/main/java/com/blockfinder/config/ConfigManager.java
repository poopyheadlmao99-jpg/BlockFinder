package com.blockfinder.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Loads, validates and saves config/blockfinder.json. */
public class ConfigManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("blockfinder");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private final Path file = FabricLoader.getInstance().getConfigDir().resolve("blockfinder.json");
	private BlockFinderConfig config = new BlockFinderConfig();

	public BlockFinderConfig get() {
		return config;
	}

	public void load() {
		if (!Files.exists(file)) {
			save();
			return;
		}
		try {
			BlockFinderConfig loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), BlockFinderConfig.class);
			if (loaded != null) {
				config = loaded;
			}
			sanitize();
		} catch (IOException | RuntimeException e) {
			// Keep the broken file for the user to inspect, then continue with defaults.
			LOGGER.warn("Could not read {}, using defaults", file, e);
			try {
				Files.copy(file, file.resolveSibling("blockfinder.json.broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException copyError) {
				LOGGER.warn("Could not back up config", copyError);
			}
			config = new BlockFinderConfig();
		}
	}

	public void save() {
		try {
			Files.createDirectories(file.getParent());
			Path temp = file.resolveSibling("blockfinder.json.tmp");
			Files.writeString(temp, GSON.toJson(config), StandardCharsets.UTF_8);
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOGGER.error("Could not save {}", file, e);
		}
	}

	public void reset() {
		config = new BlockFinderConfig();
		save();
	}

	/** Adds a custom block. Returns null on success, otherwise a message for the user. */
	public String addCustom(String text) {
		Identifier id = Identifier.tryParse(text.trim());
		if (text.isBlank() || id == null) {
			return "Type a block ID, e.g. minecraft:beacon";
		}
		if (!Registries.BLOCK.containsId(id) || Registries.BLOCK.get(id).getDefaultState().isAir()) {
			return "Unknown block: " + id;
		}
		for (BlockEntry entry : config.blocks) {
			if (entry.id.equals(id.toString())) {
				return "Already in the list: " + id;
			}
		}
		config.blocks.add(new BlockEntry(id.toString(), 0xFFFFFFFF, true, true));
		save();
		return null;
	}

	/** Enabled entries keyed by block. IDs from mods that aren't installed are skipped. */
	public Map<Block, BlockEntry> enabledBlocks() {
		Map<Block, BlockEntry> map = new IdentityHashMap<>();
		for (BlockEntry entry : config.blocks) {
			Identifier id = Identifier.tryParse(entry.id);
			if (entry.enabled && id != null && Registries.BLOCK.containsId(id)) {
				map.put(Registries.BLOCK.get(id), entry);
			}
		}
		return map;
	}

	/** Repairs hand-edited files: clamps numbers and restores missing built-in entries. */
	private void sanitize() {
		config.radius = Math.clamp(config.radius, 16, 256);
		config.scanIntervalSeconds = Math.clamp(config.scanIntervalSeconds, 1, 30);
		config.chunksPerTick = Math.clamp(config.chunksPerTick, 1, 16);
		config.maxHighlights = Math.clamp(config.maxHighlights, 50, 1000);
		config.maxLabels = Math.clamp(config.maxLabels, 0, 200);

		Map<String, BlockEntry> merged = new LinkedHashMap<>();
		for (BlockEntry entry : new BlockFinderConfig().blocks) {
			merged.put(entry.id, entry);
		}
		List<BlockEntry> saved = config.blocks == null ? List.of() : config.blocks;
		for (BlockEntry entry : saved) {
			if (entry != null && entry.id != null && Identifier.tryParse(entry.id) != null) {
				merged.put(entry.id, entry);
			}
		}
		config.blocks = new ArrayList<>(merged.values());
	}
}
