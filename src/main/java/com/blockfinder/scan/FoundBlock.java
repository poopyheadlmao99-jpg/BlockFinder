package com.blockfinder.scan;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;

public record FoundBlock(BlockPos pos, Block block) {
}
