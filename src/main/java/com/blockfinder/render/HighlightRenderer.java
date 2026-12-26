package com.blockfinder.render;

import com.blockfinder.config.BlockEntry;
import com.blockfinder.config.BlockFinderConfig;
import com.blockfinder.config.ConfigManager;
import com.blockfinder.scan.ScanManager;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;
import net.minecraft.world.debug.gizmo.VisibilityConfigurable;

import java.util.Locale;
import java.util.Map;

/**
 * Draws boxes and labels with the 1.21.11 gizmo API. Gizmos submitted during a client tick
 * stay on screen until the next tick, so nothing is rebuilt per frame.
 */
public class HighlightRenderer {
	private final ConfigManager config;
	private final ScanManager scanner;

	public HighlightRenderer(ConfigManager config, ScanManager scanner) {
		this.config = config;
		this.scanner = scanner;
	}

	public void tick(MinecraftClient client) {
		BlockFinderConfig cfg = config.get();
		if (!cfg.active || client.world == null || client.player == null || scanner.nearest().isEmpty()) {
			return;
		}
		Map<Block, BlockEntry> enabled = config.enabledBlocks();
		int labels = 0;

		try (var ignored = client.newGizmoScope()) {
			for (ScanManager.Hit hit : scanner.nearest()) {
				BlockEntry entry = enabled.get(hit.found().block());
				BlockPos pos = hit.found().pos();
				if (entry == null || !client.world.getBlockState(pos).isOf(hit.found().block())) {
					continue;
				}
				apply(GizmoDrawing.box(pos, DrawStyle.stroked(entry.color, 2.5F)), cfg);

				if ((cfg.showDistance || cfg.showCoordinates) && labels++ < cfg.maxLabels) {
					StringBuilder text = new StringBuilder(hit.found().block().getName().getString());
					if (cfg.showDistance) {
						text.append(String.format(Locale.ROOT, "  %.1fm", hit.distance()));
					}
					if (cfg.showCoordinates) {
						text.append("  [").append(pos.getX()).append(", ").append(pos.getY()).append(", ").append(pos.getZ()).append(']');
					}
					// Grow with distance so far labels stay readable.
					float scale = 0.32F * (float) Math.clamp(hit.distance() / 8.0, 1.0, 8.0);
					Vec3d above = new Vec3d(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
					apply(GizmoDrawing.text(text.toString(), above,
							TextGizmo.Style.centered(entry.color | 0xFF000000).scaled(scale)), cfg);
				}
			}
		}
	}

	private static void apply(VisibilityConfigurable gizmo, BlockFinderConfig cfg) {
		if (cfg.throughWalls) {
			gizmo.ignoreOcclusion();
		}
	}
}
