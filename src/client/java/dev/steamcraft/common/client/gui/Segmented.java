package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class Segmented<T> extends AbstractWidget {
	private final List<T> values;
	private final Function<T, Component> label;
	private final Supplier<T> value;
	private final Consumer<T> onChange;

	Segmented(Component title, List<T> values, Function<T, Component> label, Supplier<T> value, Consumer<T> onChange) {
		super(0, 0, 100, 20, title);
		this.values = values;
		this.label = label;
		this.value = value;
		this.onChange = onChange;
	}

	private int segmentLeft(int index) {
		return getX() + getWidth() * index / values.size();
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		Font font = Minecraft.getInstance().font;
		T selected = value.get();
		for (int i = 0; i < values.size(); i++) {
			int left = segmentLeft(i);
			int width = segmentLeft(i + 1) - left + (i < values.size() - 1 ? 1 : 0);
			boolean chosen = values.get(i).equals(selected);
			boolean hovered = active && Ui.inside(mouseX, mouseY, left, getY(), width, getHeight());
			Ui.button(graphics, font, label.apply(values.get(i)), left, getY(), width, getHeight(), active, hovered && !chosen,
					chosen ? Ui.Look.SELECTED : Ui.Look.NORMAL);
		}
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return click(event.x(), event.y(), event.button());
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return click(mouseX, mouseY, button);
	}
	//?}

	private boolean click(double mouseX, double mouseY, int button) {
		if (!active || !visible || button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) return false;
		for (int i = 0; i < values.size(); i++) {
			if (mouseX >= segmentLeft(i) && mouseX < segmentLeft(i + 1)) {
				T picked = values.get(i);
				if (!picked.equals(value.get())) {
					Gfx.playClick();
					onChange.accept(picked);
				}
				return true;
			}
		}
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, getMessage());
	}
}
