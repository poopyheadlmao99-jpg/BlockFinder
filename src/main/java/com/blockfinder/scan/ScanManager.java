package com.blockfinder.scan;

import com.blockfinder.config.BlockFinderConfig;
import com.blockfinder.config.ConfigManager;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Keeps search results per chunk. A queue of chunks is worked off a few per tick,
 * so no single tick ever scans the whole loaded area.
 */
public class ScanManager {
	public record Hit(FoundBlock found, double distance) {
	}

	public record Stats(int count, double nearest) {
	}

	private static final long TICK_BUDGET_NANOS = 2_000_000L; // stop early after 2 ms
	private static final int REFRESH_TICKS = 5;

	private final ConfigManager config;
	private final Map<Long, List<FoundBlock>> results = new HashMap<>();
	private final LinkedHashSet<Long> queue = new LinkedHashSet<>();
	private final Map<Block, Stats> stats = new IdentityHashMap<>();
	private List<Hit> nearest = List.of();
	private Set<Block> targets = Set.of();
	private ClientWorld world;
	private ChunkPos center;
	private int radius;
	private int intervalTimer;
	private int refreshTimer;

	public ScanManager(ConfigManager config) {
		this.config = config;
	}

	public void reset() {
		results.clear();
		queue.clear();
		stats.clear();
		nearest = List.of();
		world = null;
		center = null;
	}

	public void onChunkLoad(ChunkPos pos) {
		if (center != null && inRange(pos.x, pos.z)) {
			queue.addFirst(pos.toLong());
		}
	}

	public void onChunkUnload(ChunkPos pos) {
		queue.remove(pos.toLong());
		results.remove(pos.toLong());
	}

	public List<Hit> nearest() {
		return nearest;
	}

	public Stats stats(Block block) {
		return stats.get(block);
	}

	public void tick(MinecraftClient client) {
		BlockFinderConfig cfg = config.get();
		if (client.world == null || client.player == null || !cfg.active) {
			if (world != null) reset();
			return;
		}

		// Cheap to rebuild (a few dozen entries), and picks up GUI changes immediately.
		Set<Block> wanted = Collections.newSetFromMap(new IdentityHashMap<>());
		wanted.addAll(config.enabledBlocks().keySet());
		ChunkPos here = client.player.getChunkPos();

		if (client.world != world || !wanted.equals(targets) || cfg.radius != radius) {
			reset();
			world = client.world;
			targets = wanted;
			radius = cfg.radius;
			center = here;
			enqueueArea(true);
		} else if (!here.equals(center)) {
			center = here;
			enqueueArea(false); // only chunks that have no results yet
		}

		if (queue.isEmpty() && ++intervalTimer >= cfg.scanIntervalSeconds * 20) {
			intervalTimer = 0;
			enqueueArea(true); // periodic refresh picks up placed or revealed blocks
		}

		processQueue(cfg.chunksPerTick);

		if (++refreshTimer >= REFRESH_TICKS) {
			refreshTimer = 0;
			refreshNearest(client.player.getEyePos(), cfg);
		}
	}

	private int chunkRadius() {
		return (radius + 15) / 16;
	}

	private boolean inRange(int x, int z) {
		return Math.abs(x - center.x) <= chunkRadius() && Math.abs(z - center.z) <= chunkRadius();
	}

	/** Queues chunks around the player, nearest first, and drops results that fell out of range. */
	private void enqueueArea(boolean rescanKnown) {
		results.keySet().removeIf(key -> !inRange(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key)));
		List<ChunkPos> area = new ArrayList<>();
		int r = chunkRadius();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				area.add(new ChunkPos(center.x + dx, center.z + dz));
			}
		}
		area.sort(Comparator.comparingInt(p -> (p.x - center.x) * (p.x - center.x) + (p.z - center.z) * (p.z - center.z)));
		for (ChunkPos pos : area) {
			if (rescanKnown || !results.containsKey(pos.toLong())) {
				queue.add(pos.toLong());
			}
		}
	}

	private void processQueue(int maxChunks) {
		if (targets.isEmpty()) {
			queue.clear();
			return;
		}
		long deadline = System.nanoTime() + TICK_BUDGET_NANOS;
		int done = 0;
		while (done < maxChunks && !queue.isEmpty() && System.nanoTime() < deadline) {
			long key = queue.removeFirst();
			WorldChunk chunk = world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
			if (chunk == null) {
				continue; // not loaded; CHUNK_LOAD will queue it later
			}
			results.put(key, ChunkScanner.scan(chunk, targets));
			done++;
		}
	}

	/** Picks the closest N results with a bounded heap and counts matches per block. */
	private void refreshNearest(Vec3d eye, BlockFinderConfig cfg) {
		PriorityQueue<Hit> heap = new PriorityQueue<>(Comparator.comparingDouble(Hit::distance).reversed());
		stats.clear();
		for (List<FoundBlock> list : results.values()) {
			for (FoundBlock found : list) {
				double distance = Math.sqrt(found.pos().getSquaredDistanceFromCenter(eye.x, eye.y, eye.z));
				// Re-check the live block so mined blocks vanish without waiting for a rescan.
				if (distance > cfg.radius || !world.getBlockState(found.pos()).isOf(found.block())) {
					continue;
				}
				Stats old = stats.get(found.block());
				stats.put(found.block(), old == null ? new Stats(1, distance)
						: new Stats(old.count() + 1, Math.min(old.nearest(), distance)));
				if (heap.size() < cfg.maxHighlights) {
					heap.add(new Hit(found, distance));
				} else if (distance < heap.peek().distance()) {
					heap.poll();
					heap.add(new Hit(found, distance));
				}
			}
		}
		List<Hit> sorted = new ArrayList<>(heap);
		sorted.sort(Comparator.comparingDouble(Hit::distance));
		nearest = sorted;
	}
}
