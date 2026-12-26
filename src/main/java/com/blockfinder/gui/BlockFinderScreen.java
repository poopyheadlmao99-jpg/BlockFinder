package com.blockfinder.gui;

import com.blockfinder.config.BlockEntry;
import com.blockfinder.config.BlockFinderConfig;
import com.blockfinder.config.ConfigManager;
import com.blockfinder.scan.ScanManager;
import net.minecraft.block.Block;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** Main menu: search box, block list with switches, and global settings. */
public class BlockFinderScreen extends Screen {
	private static final int ROW = 22;

	private final ConfigManager config;
	private final ScanManager scanner;
	private TextFieldWidget search;
	private String query = "";
	private String message = "";
	private boolean confirmReset;
	private int left, top, panelWidth, panelHeight, listTop, listBottom;
	private int scroll;

	public BlockFinderScreen(ConfigManager config, ScanManager scanner) {
		super(Text.literal("BlockFinder"));
		this.config = config;
		this.scanner = scanner;
	}

	@Override
	protected void init() {
		BlockFinderConfig cfg = config.get();
		panelWidth = Math.min(380, width - 10);
		panelHeight = Math.min(300, height - 10);
		left = (width - panelWidth) / 2;
		top = (height - panelHeight) / 2;
		listTop = top + 46;
		listBottom = top + panelHeight - 72;

		search = new TextFieldWidget(textRenderer, left + 8, top + 20, panelWidth - 80, 20, Text.literal("Search"));
		search.setMaxLength(100);
		search.setPlaceholder(Text.literal("Search, or type a block ID to add"));
		search.setText(query);
		search.setChangedListener(text -> {
			query = text;
			message = "";
			scroll = 0;
		});
		addDrawableChild(search);
		addDrawableChild(ButtonWidget.builder(Text.literal("Add ID"), b -> addCustom())
				.dimensions(left + panelWidth - 68, top + 20, 60, 20).build());

		int w = (panelWidth - 24) / 3;
		int x1 = left + 8, x2 = x1 + w + 4, x3 = x2 + w + 4;
		int y = top + panelHeight - 68;
		addDrawableChild(new SettingSlider(x1, y, w, "Range", 16, 256, cfg.radius, v -> cfg.radius = v));
		addDrawableChild(new SettingSlider(x2, y, w, "Interval (s)", 1, 30, cfg.scanIntervalSeconds, v -> cfg.scanIntervalSeconds = v));
		addDrawableChild(new SettingSlider(x3, y, w, "Max boxes", 50, 1000, cfg.maxHighlights, v -> cfg.maxHighlights = v));

		toggle(x1, y + 22, w, "Distance", () -> cfg.showDistance, () -> cfg.showDistance = !cfg.showDistance);
		toggle(x2, y + 22, w, "Coords", () -> cfg.showCoordinates, () -> cfg.showCoordinates = !cfg.showCoordinates);
		toggle(x3, y + 22, w, "See-through", () -> cfg.throughWalls, () -> cfg.throughWalls = !cfg.throughWalls);
		toggle(x1, y + 44, w, "Highlighting", () -> cfg.active, () -> cfg.active = !cfg.active);

		confirmReset = false;
		addDrawableChild(ButtonWidget.builder(Text.literal("Reset defaults"), button -> {
			if (!confirmReset) {
				confirmReset = true;
				button.setMessage(Text.literal("Click to confirm"));
				return;
			}
			config.reset();
			query = "";
			scroll = 0;
			clearAndInit(); // rebuild widgets against the fresh config object
		}).dimensions(x2, y + 44, w, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(x3, y + 44, w, 20).build());
	}

	private void toggle(int x, int y, int w, String label, BooleanSupplier value, Runnable flip) {
		addDrawableChild(ButtonWidget.builder(toggleText(label, value), button -> {
			flip.run();
			button.setMessage(toggleText(label, value));
		}).dimensions(x, y, w, 20).build());
	}

	private static Text toggleText(String label, BooleanSupplier value) {
		return Text.literal(label + ": " + (value.getAsBoolean() ? "ON" : "OFF"));
	}

	private void addCustom() {
		String error = config.addCustom(query);
		if (error == null) {
			search.setText("");
			message = "Block added";
		} else {
			message = error;
		}
	}

	private static Block blockOf(BlockEntry entry) {
		Identifier id = Identifier.tryParse(entry.id);
		return id != null && Registries.BLOCK.containsId(id) ? Registries.BLOCK.get(id) : null;
	}

	private static String nameOf(BlockEntry entry) {
		Block block = blockOf(entry);
		return block == null ? entry.id + " (not installed)" : block.getName().getString();
	}

	private List<BlockEntry> filtered() {
		String needle = query.trim().toLowerCase(Locale.ROOT);
		return config.get().blocks.stream()
				.filter(e -> needle.isEmpty() || e.id.contains(needle) || nameOf(e).toLowerCase(Locale.ROOT).contains(needle))
				.toList();
	}

	private int visibleRows() {
		return Math.max(1, (listBottom - listTop) / ROW);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(left, top, left + panelWidth, top + panelHeight, 0xE6151821);
		context.fill(left, top, left + panelWidth, top + 2, 0xFF33E0FF);
		context.drawTextWithShadow(textRenderer, title, left + 8, top + 8, 0xFFFFFFFF);
		context.drawTextWithShadow(textRenderer, message, left + 80, top + 8, 0xFFFFC857);

		List<BlockEntry> entries = filtered();
		scroll = Math.clamp(scroll, 0, Math.max(0, entries.size() - visibleRows()));
		int right = left + panelWidth - 8;

		for (int i = 0; i < visibleRows() && i + scroll < entries.size(); i++) {
			BlockEntry entry = entries.get(i + scroll);
			Block block = blockOf(entry);
			int y = listTop + i * ROW;
			boolean hover = mouseX >= left + 8 && mouseX < right && mouseY >= y && mouseY < y + ROW - 2;
			context.fill(left + 8, y, right, y + ROW - 2, hover ? 0xFF2A3040 : 0xFF1F2430);
			if (block != null) {
				context.drawItem(new ItemStack(block.asItem()), left + 11, y + 2);
			}
			context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(nameOf(entry), panelWidth - 200),
					left + 32, y + 6, 0xFFFFFFFF);

			ScanManager.Stats found = block == null ? null : scanner.stats(block);
			if (entry.enabled && found != null) {
				String info = String.format(Locale.ROOT, "%d, %.0fm", found.count(), found.nearest());
				context.drawTextWithShadow(textRenderer, info, right - 92 - textRenderer.getWidth(info), y + 6, 0xFF9AA4B8);
			}
			if (entry.custom) {
				context.drawTextWithShadow(textRenderer, "X", right - 78, y + 6, 0xFFFF6B6B);
			}
			// Color swatch
			context.fill(right - 60, y + 3, right - 44, y + 17, 0xFFFFFFFF);
			context.fill(right - 59, y + 4, right - 45, y + 16, entry.color | 0xFF000000);
			// On/off switch
			context.fill(right - 34, y + 5, right - 6, y + 15, entry.enabled ? 0xFF2E9E5B : 0xFF555B68);
			int knob = entry.enabled ? right - 16 : right - 36;
			context.fill(knob, y + 3, knob + 12, y + 17, 0xFFF2F4F8);
		}
		if (entries.isEmpty()) {
			context.drawTextWithShadow(textRenderer, "No match. Press Add ID to add it.", left + 12, listTop + 6, 0xFF9AA4B8);
		}
		super.render(context, mouseX, mouseY, delta); // widgets on top of the panel
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) {
			return true;
		}
		double x = click.x(), y = click.y();
		int right = left + panelWidth - 8;
		if (click.button() != 0 || x < left + 8 || x >= right || y < listTop) {
			return false;
		}
		int row = (int) (y - listTop) / ROW;
		List<BlockEntry> entries = filtered();
		int index = row + scroll;
		if (row >= visibleRows() || index >= entries.size()) {
			return false;
		}
		BlockEntry entry = entries.get(index);
		if (entry.custom && x >= right - 84 && x < right - 66) {
			config.get().blocks.remove(entry);
		} else if (x >= right - 62 && x < right - 42) {
			client.setScreen(new ColorScreen(this, entry, nameOf(entry)));
		} else {
			entry.enabled = !entry.enabled;
		}
		config.save();
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (mouseY >= listTop && mouseY < listBottom) {
			scroll -= (int) Math.signum(vertical);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (search.isFocused() && (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER)) {
			addCustom();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		config.save();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
