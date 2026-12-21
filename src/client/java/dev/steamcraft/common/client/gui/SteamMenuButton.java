package dev.steamcraft.common.client.gui;

import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.SteamPeople;
import dev.steamcraft.core.steam.SteamFriend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9
/*import net.minecraft.client.input.InputWithModifiers;*/
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SteamMenuButton extends AbstractButton {
	private final Screen parent;

	public SteamMenuButton(Screen parent, int x, int y, int width, int height) {
		super(x, y, width, height, Component.translatable("steamcraft.menu.button"));
		this.parent = parent;
	}

	//? if >=1.21.9 {
	/*@Override
	public void onPress(InputWithModifiers input) {
		open();
	}
	*///?} else {
	@Override
	public void onPress() {
		open();
	}
	//?}

	private void open() {
		Ui.notePress();
		Minecraft.getInstance().setScreen(new SteamCraftScreen(parent));
	}

	//? if >=26.4 {
	/*@Override
	protected void renderContents(GuiGraphics graphics) {
		draw(graphics);
	}
	*///?} else if >=1.21.11 {
	/*@Override
	protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		draw(graphics);
	}
	*///?} else {
	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		draw(graphics);
	}
	//?}

	private void draw(GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		//? if >=26.4 {
		/*boolean hovered = active && isHighlighted();
		*///?} else {
		boolean hovered = active && isHoveredOrFocused();
		//?}
		Ui.button(graphics, getX(), getY(), getWidth(), getHeight(), active, hovered);
		int shift = active && Ui.pressed(hovered) ? 1 : 0;
		int color = active ? Ui.TEXT : Ui.TEXT_DISABLED;
		if (getHeight() < 2 * minecraft.font.lineHeight + 6) {
			Gfx.label(graphics, minecraft.font, getMessage(), getX() + 2, getY() + shift, getRight() - 2, getBottom() + shift, color);
			return;
		}
		int middle = getY() + getHeight() / 2 + shift;
		graphics.drawCenteredString(minecraft.font, getMessage(), getX() + getWidth() / 2, middle - minecraft.font.lineHeight, color);
		graphics.drawCenteredString(minecraft.font, detail(), getX() + getWidth() / 2, middle + 1, 0xFF8FCFC9);
	}

	private static Component detail() {
		if (SteamRuntime.client() == null) return Component.translatable("steamcraft.menu.no_steam");
		int hosting = 0;
		for (SteamFriend friend : SteamPeople.friends()) {
			if (friend.hosting != null) hosting++;
		}
		return hosting > 0 ? Component.translatable("steamcraft.menu.hosting", hosting) : Component.translatable("steamcraft.menu.idle");
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
