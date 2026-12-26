package com.blockfinder.gui;

import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

/** Integer slider with a "Label: value" caption. */
class SettingSlider extends SliderWidget {
	private final String label;
	private final int min;
	private final int max;
	private final IntConsumer onChange;

	SettingSlider(int x, int y, int width, String label, int min, int max, int current, IntConsumer onChange) {
		super(x, y, width, 20, Text.empty(), (current - min) / (double) (max - min));
		this.label = label;
		this.min = min;
		this.max = max;
		this.onChange = onChange;
		updateMessage();
	}

	private int intValue() {
		return min + (int) Math.round(value * (max - min));
	}

	/** Moves the knob without firing the callback. */
	void show(int newValue) {
		value = (newValue - min) / (double) (max - min);
		updateMessage();
	}

	@Override
	protected void updateMessage() {
		setMessage(Text.literal(label + ": " + intValue()));
	}

	@Override
	protected void applyValue() {
		onChange.accept(intValue());
	}
}
