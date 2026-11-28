package dev.steamcraft.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.CommonComponents;

import java.util.function.Consumer;

final class Decoration extends AbstractWidget {
	private final Consumer<GuiGraphics> painter;

	Decoration(Consumer<GuiGraphics> painter) {
		super(0, 0, 0, 0, CommonComponents.EMPTY);
		this.painter = painter;
		active = false;
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		painter.accept(graphics);
	}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return false;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
