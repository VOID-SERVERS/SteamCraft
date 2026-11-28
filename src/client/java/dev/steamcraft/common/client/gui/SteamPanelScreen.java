package dev.steamcraft.common.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class SteamPanelScreen extends Screen {
	private final Screen parent;

	public SteamPanelScreen(Screen parent) {
		super(Component.translatable("steamcraft.panel.title"));
		this.parent = parent;
	}

	public static AbstractWidget openButton(Screen parent, int x, int y, int width, int height) {
		FlatButton button = new FlatButton(Component.translatable("steamcraft.panel.title"), () -> Minecraft.getInstance().setScreen(new SteamPanelScreen(parent)));
		button.setRectangle(width, height, x, y);
		return button;
	}

	@Override
	protected void init() {
		Gfx.closePopup();
		int panelWidth = Math.min(width - 16, 260);
		SteamPanel.addTo(this, new ScreenRectangle((width - panelWidth) / 2, 8, panelWidth, height - 44), this::addRenderableWidget);
		FlatButton back = new FlatButton(Component.literal("← ").append(CommonComponents.GUI_BACK), this::onClose);
		back.setRectangle(200, 20, width / 2 - 100, height - 28);
		addRenderableWidget(back);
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
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Gfx.drawOverlays(graphics, mouseX, mouseY);
	}

	@Override
	public void removed() {
		Gfx.closePopup();
		super.removed();
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
