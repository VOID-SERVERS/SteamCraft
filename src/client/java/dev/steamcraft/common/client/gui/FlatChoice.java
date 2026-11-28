package dev.steamcraft.common.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class FlatChoice<T> extends FlatButton {
	private final Component title;
	private final List<T> values;
	private final Function<T, Component> label;
	private final Supplier<T> value;
	private final Consumer<T> onChange;
	private boolean showTitle = true;

	FlatChoice(Component title, List<T> values, Function<T, Component> label, Supplier<T> value, Consumer<T> onChange) {
		super(title, () -> {
		});
		this.title = title;
		this.values = values;
		this.label = label;
		this.value = value;
		this.onChange = onChange;
	}

	FlatChoice<T> valueOnly() {
		showTitle = false;
		return this;
	}

	static <T> List<PopupMenu.Item> items(List<T> values, Function<T, Component> label, T selected, Consumer<T> onChange) {
		List<PopupMenu.Item> items = new ArrayList<>();
		for (T option : values) {
			Component text = Component.literal(option.equals(selected) ? "✔ " : "   ").append(label.apply(option));
			items.add(new PopupMenu.Item(text, () -> onChange.accept(option)));
		}
		return items;
	}

	@Override
	void drawFace(GuiGraphics graphics, boolean highlighted) {
		Font font = Minecraft.getInstance().font;
		Ui.button(graphics, getX(), getY(), getWidth(), getHeight(), active, highlighted);
		Component current = label.apply(value.get());
		Component text = showTitle ? Component.translatable("options.generic_value", title, current) : current;
		int color = active ? Ui.TEXT : Ui.TEXT_DISABLED;
		int shift = active && Ui.pressed(highlighted) ? 1 : 0;
		Gfx.label(graphics, font, text, getX() + 4, getY() + shift, getRight() - 14, getBottom() + shift, color);
		graphics.drawString(font, "▼", getRight() - 11, getY() + (getHeight() - 8) / 2 + shift, color);
	}

	@Override
	void press() {
		PopupMenu.show(Minecraft.getInstance().font, items(values, label, value.get(), onChange), getX(), getBottom(), getWidth());
	}
}
