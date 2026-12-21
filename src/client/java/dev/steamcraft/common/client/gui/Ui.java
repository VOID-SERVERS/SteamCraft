package dev.steamcraft.common.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class Ui {
	static final int ACCENT = 0xFF3FB8AF;
	static final int TEXT = 0xFFFFFFFF;
	static final int TEXT_DIM = 0xFF9A9A9A;
	static final int TEXT_DISABLED = 0xFF6A6A6A;
	static final int PANEL = 0x90000000;
	static final int PANEL_BORDER = 0x40FFFFFF;
	static final int CARD = 0x60000000;
	static final int CARD_HOVER = 0x60202020;
	static final int HOVER = 0x20FFFFFF;
	static final int SELECTED = 0x40FFFFFF;
	static final int SEPARATOR = 0x30FFFFFF;
	private static final int OUTLINE = 0xFF0A0D0F;
	private static final int FIELD = 0xC0080A0C;
	private static final int BORDER = 0xFF3E4A52;
	private static final long PRESS_MILLIS = 150;

	private static long lastPress;

	enum Look {
		NORMAL(0xFF3A4247, 0xFF262C30, 0xFF4A5459, 0xFF323A3E, 0xFF5F6B72, 0xFF14181A),
		PRIMARY(0xFF2C6B67, 0xFF1F4E4B, 0xFF347A75, 0xFF255A56, 0xFF4E9690, 0xFF0F2C2A),
		SELECTED(0xFF2E7F79, 0xFF1F5E59, 0xFF379790, 0xFF27706A, 0xFF6CC7C0, 0xFF0F3532);

		final int top;
		final int bottom;
		final int hoverTop;
		final int hoverBottom;
		final int light;
		final int shadow;

		Look(int top, int bottom, int hoverTop, int hoverBottom, int light, int shadow) {
			this.top = top;
			this.bottom = bottom;
			this.hoverTop = hoverTop;
			this.hoverBottom = hoverBottom;
			this.light = light;
			this.shadow = shadow;
		}
	}

	private Ui() {
	}

	static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, PANEL);
		Gfx.outline(graphics, x, y, width, height, PANEL_BORDER);
	}

	static void notePress() {
		lastPress = System.currentTimeMillis();
	}

	static boolean pressed(boolean hovered) {
		//? if >=26.4 {
		/*return hovered && System.currentTimeMillis() - lastPress < PRESS_MILLIS;
		*///?} else {
		return hovered && Minecraft.getInstance().mouseHandler.isLeftPressed();
		//?}
	}

	static void button(GuiGraphics graphics, int x, int y, int width, int height, boolean active, boolean hovered) {
		button(graphics, x, y, width, height, active, hovered, Look.NORMAL);
	}

	static void button(GuiGraphics graphics, int x, int y, int width, int height, boolean active, boolean hovered, Look look) {
		int right = x + width;
		int bottom = y + height;
		if (!active) {
			graphics.fill(x, y, right, bottom, 0xA0181B1D);
			Gfx.outline(graphics, x, y, width, height, 0xFF2A2F33);
			return;
		}
		boolean pressed = pressed(hovered);
		graphics.fill(x, y, right, bottom, OUTLINE);
		graphics.fillGradient(x + 1, y + 1, right - 1, bottom - 1, hovered ? look.hoverTop : look.top, hovered ? look.hoverBottom : look.bottom);
		int topEdge = pressed ? look.shadow : look.light;
		int bottomEdge = pressed ? look.light : look.shadow;
		graphics.fill(x + 1, y + 1, right - 1, y + 2, topEdge);
		graphics.fill(x + 1, bottom - 2, right - 1, bottom - 1, bottomEdge);
		if (hovered && look == Look.NORMAL) Gfx.outline(graphics, x, y, width, height, ACCENT);
	}

	static void button(GuiGraphics graphics, Font font, Component label, int x, int y, int width, int height, boolean active, boolean hovered) {
		button(graphics, font, label, x, y, width, height, active, hovered, Look.NORMAL);
	}

	static void button(GuiGraphics graphics, Font font, Component label, int x, int y, int width, int height, boolean active, boolean hovered, Look look) {
		button(graphics, x, y, width, height, active, hovered, look);
		int shift = active && pressed(hovered) ? 1 : 0;
		Gfx.label(graphics, font, label, x + 3, y + shift, x + width - 3, y + height + shift, active ? TEXT : TEXT_DISABLED);
	}

	static void field(GuiGraphics graphics, int x, int y, int width, int height, boolean focused, boolean hovered) {
		graphics.fill(x, y, x + width, y + height, FIELD);
		graphics.fill(x + 1, y + 1, x + width - 1, y + 2, 0xFF050607);
		Gfx.outline(graphics, x, y, width, height, focused ? ACCENT : hovered ? 0xFF5A6A74 : BORDER);
	}

	static void toggle(GuiGraphics graphics, int x, int y, int width, int height, boolean on, boolean hovered) {
		graphics.fill(x, y, x + width, y + height, OUTLINE);
		graphics.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, on ? 0xFF2A8A83 : 0xFF1C2124, on ? 0xFF1F5E59 : 0xFF262C30);
		if (hovered) Gfx.outline(graphics, x, y, width, height, ACCENT);
		int knob = height - 4;
		int knobX = on ? x + width - knob - 2 : x + 2;
		graphics.fill(knobX, y + 2, knobX + knob, y + 2 + knob, on ? TEXT : 0xFF8A8A8A);
		graphics.fill(knobX, y + 1 + knob, knobX + knob, y + 2 + knob, on ? 0xFFB0B0B0 : 0xFF5A5A5A);
	}

	static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
