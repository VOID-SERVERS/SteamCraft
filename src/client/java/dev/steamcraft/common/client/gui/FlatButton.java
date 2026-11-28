package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.Component;

class FlatButton extends AbstractWidget {
	private final Runnable onPress;
	private Ui.Look look = Ui.Look.NORMAL;

	FlatButton(Component label, Runnable onPress) {
		super(0, 0, 100, 20, label);
		this.onPress = onPress;
	}

	FlatButton primary() {
		look = Ui.Look.PRIMARY;
		return this;
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		drawFace(graphics, active && (isHovered() || isFocused()));
	}

	void drawFace(GuiGraphics graphics, boolean highlighted) {
		Ui.button(graphics, Minecraft.getInstance().font, getMessage(), getX(), getY(), getWidth(), getHeight(), active, highlighted, look);
	}

	void press() {
		onPress.run();
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return click(event.x(), event.y(), event.button());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return key(event.key());
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return click(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return key(keyCode);
	}
	//?}

	boolean click(double mouseX, double mouseY, int button) {
		if (!active || !visible || button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) return false;
		Gfx.playClick();
		press();
		return true;
	}

	private boolean key(int keyCode) {
		if (!active || !visible || !isFocused()) return false;
		if (keyCode != InputConstants.KEY_RETURN && keyCode != InputConstants.KEY_SPACE && keyCode != InputConstants.KEY_NUMPADENTER) return false;
		Gfx.playClick();
		press();
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, getMessage());
	}
}
