package com.blockfinder.scan;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Scans one chunk. Sections whose palette holds no target are skipped without reading blocks. */
final class ChunkScanner {
	private static final int MAX_PER_CHUNK = 1024; // bounds memory for very common blocks

	static List<FoundBlock> scan(WorldChunk chunk, Set<Block> targets) {
		List<FoundBlock> found = new ArrayList<>();
		ChunkSection[] sections = chunk.getSectionArray();
		int startX = chunk.getPos().getStartX();
		int startZ = chunk.getPos().getStartZ();

		for (int i = 0; i < sections.length; i++) {
			ChunkSection section = sections[i];
			if (section.isEmpty() || !section.hasAny(state -> targets.contains(state.getBlock()))) {
				continue;
			}
			int startY = chunk.sectionIndexToCoord(i) << 4;
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState state = section.getBlockState(x, y, z);
						if (targets.contains(state.getBlock())) {
							found.add(new FoundBlock(new BlockPos(startX + x, startY + y, startZ + z), state.getBlock()));
							if (found.size() >= MAX_PER_CHUNK) {
								return found;
							}
						}
					}
				}
			}
		}
		return found;
	}
}
