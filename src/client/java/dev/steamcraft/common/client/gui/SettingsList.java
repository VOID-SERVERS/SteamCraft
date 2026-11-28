package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.SteamOverlay;
import dev.steamcraft.common.client.SteamPeople;
import dev.steamcraft.core.identity.SteamIds;
import dev.steamcraft.core.steam.SteamClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class SettingsList extends AbstractWidget {
	private static final int SECTION_HEIGHT = 18;
	private static final int ACCOUNT_HEIGHT = 32;
	private static final int PADDING = 6;
	private static final int GAP = 2;
	private static final int AVATAR = 20;
	private static final int BUTTON_HEIGHT = 16;
	private static final int TOGGLE_WIDTH = 22;
	private static final int TOGGLE_HEIGHT = 12;
	private static final int SCROLL_STEP = 20;

	sealed interface Row permits Section, Account, Option {
	}

	record Section(Component title) implements Row {
	}

	record Account() implements Row {
	}

	record Option(Component title, Component note, Control control) implements Row {
	}

	sealed interface Control permits Toggle, Choice {
	}

	record Toggle(BooleanSupplier value, Consumer<Boolean> onChange) implements Control {
	}

	record Choice<T>(List<T> values, Function<T, Component> label, Supplier<T> value, Consumer<T> onChange) implements Control {
		Component current() {
			return label.apply(value.get());
		}

		List<PopupMenu.Item> items() {
			return FlatChoice.items(values, label, value.get(), onChange);
		}
	}

	private final Font font;
	private final List<Row> rows;
	private double scroll;

	SettingsList(Font font, List<Row> rows) {
		super(0, 0, 100, 100, CommonComponents.EMPTY);
		this.font = font;
		this.rows = rows;
	}

	private int rowHeight(Row row) {
		if (row instanceof Section) return SECTION_HEIGHT;
		if (row instanceof Account) return ACCOUNT_HEIGHT + GAP;
		Option option = (Option) row;
		int lines = option.note() == null ? 0 : font.split(option.note(), textWidth(option)).size();
		return PADDING * 2 + font.lineHeight + lines * font.lineHeight + (lines > 0 ? 2 : 0) + GAP;
	}

	private int textWidth(Option option) {
		return Math.max(40, width - 4 * PADDING - controlWidth(option.control()) - 4);
	}

	private int controlWidth(Control control) {
		if (control instanceof Toggle) return TOGGLE_WIDTH;
		Choice<?> choice = (Choice<?>) control;
		int widest = 0;
		for (Object value : choice.values()) widest = Math.max(widest, font.width(labelOf(choice, value)));
		return Math.min(widest + 24, width / 2);
	}

	@SuppressWarnings("unchecked")
	private static <T> Component labelOf(Choice<T> choice, Object value) {
		return choice.label().apply((T) value);
	}

	private int contentHeight() {
		int height = 4;
		for (Row row : rows) height += rowHeight(row);
		return height;
	}

	private double maxScroll() {
		return Math.max(0, contentHeight() - height);
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		scroll = Mth.clamp(scroll, 0, maxScroll());
		graphics.enableScissor(getX(), getY(), getRight(), getBottom());
		boolean overList = !PopupMenu.isOpen() && isMouseOver(mouseX, mouseY);
		int y = getY() + 2 - (int) scroll;
		for (Row row : rows) {
			int height = rowHeight(row);
			if (y + height > getY() && y < getBottom()) renderRow(graphics, row, y, overList, mouseX, mouseY);
			y += height;
		}
		graphics.disableScissor();
		if (maxScroll() > 0) {
			int barHeight = Math.max(16, height * height / contentHeight());
			int barY = getY() + (int) ((height - barHeight) * (scroll / maxScroll()));
			graphics.fill(getRight() - 3, barY, getRight() - 1, barY + barHeight, 0x80FFFFFF);
		}
	}

	private int cardRight() {
		return getRight() - (maxScroll() > 0 ? 6 : 2);
	}

	private void renderRow(GuiGraphics graphics, Row row, int y, boolean overList, int mouseX, int mouseY) {
		int left = getX() + 2;
		int right = cardRight();
		if (row instanceof Section section) {
			graphics.drawString(font, section.title(), left + 2, y + 7, 0xFFA0A0A0, false);
			return;
		}
		if (row instanceof Account) {
			renderAccount(graphics, left, right, y, overList, mouseX, mouseY);
			return;
		}
		Option option = (Option) row;
		int bottom = y + rowHeight(row) - GAP;
		boolean hovered = overList && mouseY >= y && mouseY < bottom;
		graphics.fill(left, y, right, bottom, hovered ? Ui.CARD_HOVER : Ui.CARD);
		int textX = left + PADDING;
		graphics.drawString(font, option.title(), textX, y + PADDING, 0xFFFFFFFF, false);
		if (option.note() != null) {
			int lineY = y + PADDING + font.lineHeight + 2;
			for (FormattedCharSequence line : font.split(option.note(), textWidth(option))) {
				graphics.drawString(font, line, textX, lineY, 0xFF9A9A9A, false);
				lineY += font.lineHeight;
			}
		}
		int controlWidth = controlWidth(option.control());
		int controlX = right - PADDING - controlWidth;
		int centerY = y + (bottom - y) / 2;
		if (option.control() instanceof Toggle toggle) {
			boolean on = toggle.value().getAsBoolean();
			Ui.toggle(graphics, controlX, centerY - TOGGLE_HEIGHT / 2, TOGGLE_WIDTH, TOGGLE_HEIGHT, on, hovered);
		} else {
			Choice<?> choice = (Choice<?>) option.control();
			int top = centerY - BUTTON_HEIGHT / 2;
			boolean overControl = hovered && mouseX >= controlX && mouseX < controlX + controlWidth && mouseY >= top && mouseY < top + BUTTON_HEIGHT;
			Ui.button(graphics, controlX, top, controlWidth, BUTTON_HEIGHT, true, overControl);
			Gfx.label(graphics, font, choice.current(), controlX + 4, top, controlX + controlWidth - 12, top + BUTTON_HEIGHT, Ui.TEXT);
			graphics.drawString(font, "▼", controlX + controlWidth - 10, top + 4, 0xFFFFFFFF, false);
		}
	}

	private void renderAccount(GuiGraphics graphics, int left, int right, int y, boolean overList, int mouseX, int mouseY) {
		int bottom = y + ACCOUNT_HEIGHT;
		SteamClient steam = SteamRuntime.client();
		boolean overProfile = steam != null && overList && overProfile(left, right, y, mouseX, mouseY);
		graphics.fill(left, y, right, bottom, overProfile ? Ui.CARD_HOVER : Ui.CARD);
		int avatarX = left + PADDING;
		int avatarY = y + (ACCOUNT_HEIGHT - AVATAR) / 2;
		if (steam == null) {
			graphics.fill(avatarX, avatarY, avatarX + AVATAR, avatarY + AVATAR, 0xFF3A3F47);
			graphics.drawString(font, Gfx.fit(font, Component.translatable("steamcraft.settings.steam.off"), right - avatarX - AVATAR - 12),
					avatarX + AVATAR + 6, y + (ACCOUNT_HEIGHT - font.lineHeight) / 2, 0xFFFF5555, false);
			return;
		}
		SteamPeople.drawAvatar(graphics, steam.localSteamId(), avatarX, avatarY, AVATAR);
		Component copy = Component.translatable("steamcraft.settings.copy_id");
		int buttonWidth = font.width(copy) + 12;
		int buttonX = right - PADDING - buttonWidth;
		int buttonY = y + (ACCOUNT_HEIGHT - BUTTON_HEIGHT) / 2;
		boolean overButton = overList && mouseX >= buttonX && mouseX < buttonX + buttonWidth && mouseY >= buttonY && mouseY < buttonY + BUTTON_HEIGHT;
		Ui.button(graphics, font, copy, buttonX, buttonY, buttonWidth, BUTTON_HEIGHT, true, overButton);
		String name = SteamPeople.personaName(steam.localSteamId());
		int textX = avatarX + AVATAR + 6;
		int textWidth = buttonX - 6 - textX;
		graphics.drawString(font, Gfx.fit(font, Component.literal(name != null ? name : "..."), textWidth), textX, y + 7, 0xFFFFFFFF, false);
		graphics.drawString(font, Gfx.fit(font, Component.translatable("steamcraft.settings.steam_id", SteamIds.format(steam.localSteamId())), textWidth),
				textX, y + 18, 0xFF9A9A9A, false);
		if (overProfile) Gfx.tooltip(graphics, font, font.split(Component.translatable("steamcraft.sidebar.open_profile"), 200), mouseX, mouseY);
	}

	private int copyButtonX(int right) {
		return right - PADDING - font.width(Component.translatable("steamcraft.settings.copy_id")) - 12;
	}

	private boolean overProfile(int left, int right, int y, double mouseX, double mouseY) {
		return mouseY >= y && mouseY < y + ACCOUNT_HEIGHT && mouseX >= left && mouseX < copyButtonX(right) - 4;
	}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return PopupMenu.covers(mouseX, mouseY) || super.isMouseOver(mouseX, mouseY);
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
		if (PopupMenu.consumeClick(mouseX, mouseY)) return true;
		if (!active || !visible || !super.isMouseOver(mouseX, mouseY) || button != InputConstants.MOUSE_BUTTON_LEFT) return false;
		int y = getY() + 2 - (int) scroll;
		for (Row row : rows) {
			int height = rowHeight(row);
			if (mouseY >= y && mouseY < y + height) {
				clickRow(row, y, mouseX, mouseY);
				return true;
			}
			y += height;
		}
		return true;
	}

	private void clickRow(Row row, int y, double mouseX, double mouseY) {
		int right = cardRight();
		if (row instanceof Account) {
			SteamClient steam = SteamRuntime.client();
			if (steam == null) return;
			if (overProfile(getX() + 2, right, y, mouseX, mouseY)) {
				Gfx.playClick();
				SteamOverlay.openProfile(steam.localSteamId());
				return;
			}
			int buttonX = copyButtonX(right);
			if (mouseX < buttonX || mouseX >= right - PADDING) return;
			Gfx.playClick();
			Minecraft.getInstance().keyboardHandler.setClipboard(SteamIds.format(steam.localSteamId()));
			return;
		}
		if (!(row instanceof Option option)) return;
		if (option.control() instanceof Toggle toggle) {
			Gfx.playClick();
			toggle.onChange().accept(!toggle.value().getAsBoolean());
		} else {
			Choice<?> choice = (Choice<?>) option.control();
			int controlX = right - PADDING - controlWidth(choice);
			PopupMenu.show(font, choice.items(), controlX, y + rowHeight(row) - GAP, controlWidth(choice));
			Gfx.playClick();
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!super.isMouseOver(mouseX, mouseY)) return false;
		PopupMenu.close();
		scroll = Mth.clamp(scroll - scrollY * SCROLL_STEP, 0, maxScroll());
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, getMessage());
	}
}
