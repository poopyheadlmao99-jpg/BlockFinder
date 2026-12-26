package com.blockfinder;

import com.blockfinder.config.ConfigManager;
import com.blockfinder.gui.BlockFinderScreen;
import com.blockfinder.render.HighlightRenderer;
import com.blockfinder.scan.ScanManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Entry point: wires key bindings and game events to the scanner and renderer. */
public class BlockFinderClient implements ClientModInitializer {
	public static final String MOD_ID = "blockfinder";

	@Override
	public void onInitializeClient() {
		ConfigManager config = new ConfigManager();
		config.load();
		ScanManager scanner = new ScanManager(config);
		HighlightRenderer renderer = new HighlightRenderer(config, scanner);

		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
		KeyBinding openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.blockfinder.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));
		KeyBinding toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.blockfinder.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, category));

		ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> scanner.onChunkLoad(chunk.getPos()));
		ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> scanner.onChunkUnload(chunk.getPos()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(scanner::reset)); // may fire off-thread
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());

		ClientTickEvents.END_CLIENT_TICK.register((MinecraftClient client) -> {
			while (openKey.wasPressed()) {
				client.setScreen(new BlockFinderScreen(config, scanner));
			}
			while (toggleKey.wasPressed()) {
				config.get().active = !config.get().active;
				config.save();
				if (client.player != null) {
					client.player.sendMessage(Text.literal("BlockFinder: " + (config.get().active ? "ON" : "OFF")), true);
				}
			}
			scanner.tick(client);
			renderer.tick(client);
		});
	}
}
