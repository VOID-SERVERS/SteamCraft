package dev.steamcraft.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.Component;

abstract class SteamScreen extends Screen {
	SteamScreen(Component title) {
		super(title);
	}

	//? if >=26.4 {
	/*@Override
	public void renderBackground(GuiGraphics graphics) {
		paintBackground(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
	}

	@Override
	public void render(GuiGraphics graphics) {
		super.render(graphics);
		paintForeground(graphics, graphics.mouseX(), graphics.mouseY());
		Gfx.drawOverlays(graphics, graphics.mouseX(), graphics.mouseY());
	}

	protected final void vanillaBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics);
	}
	*///?} else {
	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		paintBackground(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		paintForeground(graphics, mouseX, mouseY);
		Gfx.drawOverlays(graphics, mouseX, mouseY);
	}

	protected final void vanillaBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
	}
	//?}

	protected void paintBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		vanillaBackground(graphics, mouseX, mouseY, partialTick);
	}

	protected void paintForeground(GuiGraphics graphics, int mouseX, int mouseY) {
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return Gfx.clickPopup(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return Gfx.clickPopup(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
	}
	//?}

	@Override
	public void removed() {
		Gfx.closePopup();
		super.removed();
	}
}
