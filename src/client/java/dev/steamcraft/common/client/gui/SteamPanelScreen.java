package dev.steamcraft.common.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class SteamPanelScreen extends SteamScreen {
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

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
