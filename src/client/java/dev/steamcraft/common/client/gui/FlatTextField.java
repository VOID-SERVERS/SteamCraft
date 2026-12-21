package dev.steamcraft.common.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.Component;

final class FlatTextField extends EditBox {
	private static final int PADDING_X = 5;

	private int frameX;
	private int frameY;
	private int frameWidth;
	private int frameHeight;

	FlatTextField(Font font, Component title) {
		super(font, 0, 0, 100, 9, title);
		setBordered(false);
	}

	void setFrame(int width, int height, int x, int y) {
		frameX = x;
		frameY = y;
		frameWidth = width;
		frameHeight = height;
		setRectangle(width - 2 * PADDING_X, 9, x + PADDING_X, y + (height - 8) / 2);
	}

	//? if >=26.4 {
	/*@Override
	public void renderWidget(GuiGraphics graphics) {
		Ui.field(graphics, frameX, frameY, frameWidth, frameHeight, isFocused(), isMouseOver(graphics.mouseX(), graphics.mouseY()));
		super.renderWidget(graphics);
	}
	*///?} else {
	@Override
	public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		Ui.field(graphics, frameX, frameY, frameWidth, frameHeight, isFocused(), isMouseOver(mouseX, mouseY));
		super.renderWidget(graphics, mouseX, mouseY, partialTick);
	}
	//?}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return Gfx.isVisible(this) && Ui.inside(mouseX, mouseY, frameX, frameY, frameWidth, frameHeight);
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!isMouseOver(event.x(), event.y())) return false;
		return super.mouseClicked(new MouseButtonEvent(innerX(event.x()), innerY(event.y()), event.buttonInfo()), doubleClick);
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!isMouseOver(mouseX, mouseY)) return false;
		return super.mouseClicked(innerX(mouseX), innerY(mouseY), button);
	}
	//?}

	private double innerX(double mouseX) {
		return Gfx.clamp(mouseX, getX(), getRight() - 1);
	}

	private double innerY(double mouseY) {
		return Gfx.clamp(mouseY, getY(), getBottom() - 1);
	}
}
