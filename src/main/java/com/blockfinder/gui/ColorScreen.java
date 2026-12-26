package com.blockfinder.gui;

import com.blockfinder.config.BlockEntry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;

/** RGB + opacity editor for one block, with a hex field. */
class ColorScreen extends Screen {
	private static final String[] CHANNELS = {"Red", "Green", "Blue", "Opacity"};
	private static final int[] SHIFTS = {16, 8, 0, 24};

	private final Screen parent;
	private final BlockEntry entry;
	private final SettingSlider[] sliders = new SettingSlider[4];
	private TextFieldWidget hex;
	private boolean syncing;

	ColorScreen(Screen parent, BlockEntry entry, String name) {
		super(Text.literal("Color: " + name));
		this.parent = parent;
		this.entry = entry;
	}

	@Override
	protected void init() {
		int x = width / 2 - 100;
		int y = height / 2 - 80;
		hex = null;
		for (int i = 0; i < 4; i++) {
			int shift = SHIFTS[i];
			sliders[i] = addDrawableChild(new SettingSlider(x, y + 22 + i * 22, 200, CHANNELS[i], 0, 255,
					(entry.color >>> shift) & 0xFF, v -> {
				entry.color = (entry.color & ~(0xFF << shift)) | (v << shift);
				syncHex();
			}));
		}
		hex = new TextFieldWidget(textRenderer, x, y + 112, 96, 20, Text.literal("Hex color"));
		hex.setMaxLength(7);
		syncHex();
		hex.setChangedListener(this::fromHex);
		addDrawableChild(hex);
		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
				.dimensions(x, y + 138, 200, 20).build());
	}

	private void syncHex() {
		syncing = true;
		if (hex != null) {
			hex.setText(String.format(Locale.ROOT, "#%06X", entry.color & 0xFFFFFF));
		}
		syncing = false;
	}

	private void fromHex(String text) {
		if (syncing || !text.matches("#?[0-9a-fA-F]{6}")) {
			return;
		}
		int rgb = Integer.parseInt(text.replace("#", ""), 16);
		entry.color = (entry.color & 0xFF000000) | rgb;
		for (int i = 0; i < 3; i++) {
			sliders[i].show((rgb >>> SHIFTS[i]) & 0xFF);
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		int x = width / 2 - 100;
		int y = height / 2 - 80;
		context.fill(x - 10, y - 4, x + 210, y + 166, 0xE6151821);
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 6, 0xFFFFFFFF);
		context.fill(x + 104, y + 112, x + 200, y + 132, entry.color);
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public void close() {
		client.setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
