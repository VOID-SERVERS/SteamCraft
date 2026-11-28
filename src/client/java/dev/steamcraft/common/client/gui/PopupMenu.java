package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

final class PopupMenu {
	private static final int ITEM_HEIGHT = 13;
	private static final int SEPARATOR_HEIGHT = 5;

	private static PopupMenu shown;

	record Item(Component label, Runnable onPress) {
		static final Item SEPARATOR = new Item(null, null);

		boolean separator() {
			return label == null;
		}
	}

	private final Font font;
	private final List<Item> items;
	private final int x;
	private final int y;
	private final int width;
	private final int height;

	private PopupMenu(Font font, List<Item> items, int x, int y, int width, int height) {
		this.font = font;
		this.items = items;
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	static void show(Font font, List<Item> items, int left, int top) {
		show(font, items, left, top, 0);
	}

	static void show(Font font, List<Item> items, int left, int top, int minWidth) {
		List<Item> tidy = tidy(items);
		if (tidy.isEmpty()) {
			shown = null;
			return;
		}
		int width = 0;
		int height = 4;
		for (Item item : tidy) {
			if (item.separator()) {
				height += SEPARATOR_HEIGHT;
			} else {
				width = Math.max(width, font.width(item.label()));
				height += ITEM_HEIGHT;
			}
		}
		width = Math.max(minWidth, width + 10);
		Window window = Minecraft.getInstance().getWindow();
		int x = Mth.clamp(left, 0, Math.max(0, window.getGuiScaledWidth() - width));
		int y = Mth.clamp(top, 0, Math.max(0, window.getGuiScaledHeight() - height));
		shown = new PopupMenu(font, tidy, x, y, width, height);
	}

	static boolean isOpen() {
		return shown != null;
	}

	static boolean covers(double mouseX, double mouseY) {
		return shown != null && shown.contains(mouseX, mouseY);
	}

	static void close() {
		shown = null;
	}

	static boolean consumeClick(double mouseX, double mouseY) {
		PopupMenu open = shown;
		if (open == null) return false;
		shown = null;
		open.click(mouseX, mouseY);
		return true;
	}

	static void drawShown(GuiGraphics graphics, int mouseX, int mouseY) {
		if (shown != null) shown.draw(graphics, mouseX, mouseY);
	}

	private static List<Item> tidy(List<Item> items) {
		List<Item> tidy = new ArrayList<>();
		for (Item item : items) {
			if (item.separator() && (tidy.isEmpty() || tidy.get(tidy.size() - 1).separator())) continue;
			tidy.add(item);
		}
		while (!tidy.isEmpty() && tidy.get(tidy.size() - 1).separator()) tidy.remove(tidy.size() - 1);
		return tidy;
	}

	private boolean contains(double mouseX, double mouseY) {
		return Ui.inside(mouseX, mouseY, x, y, width, height);
	}

	private void draw(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.fill(x, y, x + width, y + height, 0xF0101416);
		Gfx.outline(graphics, x, y, width, height, 0xFF3E4A52);
		int itemY = y + 2;
		for (Item item : items) {
			if (item.separator()) {
				graphics.fill(x + 4, itemY + 2, x + width - 4, itemY + 3, 0xFF333B40);
				itemY += SEPARATOR_HEIGHT;
				continue;
			}
			boolean hovered = contains(mouseX, mouseY) && mouseY >= itemY && mouseY < itemY + ITEM_HEIGHT;
			if (hovered) {
				graphics.fill(x + 1, itemY, x + width - 1, itemY + ITEM_HEIGHT, 0xFF1F5E59);
				graphics.fill(x + 1, itemY, x + 2, itemY + ITEM_HEIGHT, Ui.ACCENT);
			}
			graphics.drawString(font, item.label(), x + 5, itemY + 3, Ui.TEXT, false);
			itemY += ITEM_HEIGHT;
		}
	}

	private void click(double mouseX, double mouseY) {
		if (!contains(mouseX, mouseY)) return;
		int itemY = y + 2;
		for (Item item : items) {
			int itemHeight = item.separator() ? SEPARATOR_HEIGHT : ITEM_HEIGHT;
			if (!item.separator() && mouseY >= itemY && mouseY < itemY + itemHeight) {
				Gfx.playClick();
				item.onPress().run();
				return;
			}
			itemY += itemHeight;
		}
	}
}
