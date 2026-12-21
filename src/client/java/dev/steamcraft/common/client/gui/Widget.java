package dev.steamcraft.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

abstract class Widget extends AbstractWidget {
	Widget(int x, int y, int width, int height, Component message) {
		super(x, y, width, height, message);
	}

	//? if >=26.4 {
	/*@Override
	protected void renderWidget(GuiGraphics graphics) {
		paint(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
	}
	*///?} else {
	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		paint(graphics, mouseX, mouseY, partialTick);
	}
	//?}

	protected abstract void paint(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);
}
