package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.steamcraft.common.client.SteamPeople;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public final class SteamList extends AbstractWidget {
	private static final long REFRESH_MILLIS = 500;
	private static final int HEADER_HEIGHT = 16;
	private static final int PERSON_HEIGHT = 22;
	private static final int CARD_HEIGHT = 40;
	private static final int CARD_GAP = 3;
	private static final int AVATAR = 16;
	private static final int CARD_AVATAR = 24;
	private static final int BUTTON_HEIGHT = 14;
	private static final int CARD_BUTTON_HEIGHT = 18;

	public sealed interface Row permits Header, Note, Person, Card {
	}

	public record Header(Component text, Runnable toggle, boolean collapsed) implements Row {
		public Header(Component text) {
			this(text, null, false);
		}
	}

	public record Note(Component text) implements Row {
	}

	public record Person(long steamId, PlayerSkin face, Component name, Component detail, int dotColor,
						 Component tooltip, Action action, List<PopupMenu.Item> menu) implements Row {
	}

	public record Card(long steamId, Component name, Component status, Component extra, int dotColor,
					   Component tooltip, Action action, List<PopupMenu.Item> menu) implements Row {
	}

	public record Action(Component label, boolean active, Component tooltip, Runnable onPress) {
	}

	private record Bounds(int x, int y, int width, int height) {
		boolean contains(double mouseX, double mouseY) {
			return Ui.inside(mouseX, mouseY, x, y, width, height);
		}
	}

	private final Supplier<List<Row>> source;
	private final Font font;
	private List<Row> rows = Collections.emptyList();
	private long refreshedAt;
	private double scroll;

	public SteamList(Font font, Supplier<List<Row>> source) {
		super(0, 0, 100, 100, CommonComponents.EMPTY);
		this.font = font;
		this.source = source;
	}

	public void refresh() {
		refreshedAt = 0;
	}

	private void refreshIfDue() {
		long now = System.currentTimeMillis();
		if (now - refreshedAt < REFRESH_MILLIS) return;
		refreshedAt = now;
		rows = source.get();
		scroll = Mth.clamp(scroll, 0, maxScroll());
	}

	private int rowHeight(Row row) {
		if (row instanceof Header) return HEADER_HEIGHT;
		if (row instanceof Note note) return font.split(note.text(), textWidth()).size() * font.lineHeight + 6;
		if (row instanceof Card) return CARD_HEIGHT + CARD_GAP;
		return PERSON_HEIGHT;
	}

	private int textWidth() {
		return width - 10;
	}

	private int contentHeight() {
		int height = 2;
		for (Row row : rows) height += rowHeight(row);
		return height;
	}

	private double maxScroll() {
		return Math.max(0, contentHeight() - height);
	}

	private int innerRight() {
		return getRight() - (maxScroll() > 0 ? 5 : 1);
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		refreshIfDue();
		graphics.fill(getX(), getY(), getRight(), getBottom(), 0x70000000);
		graphics.enableScissor(getX(), getY(), getRight(), getBottom());
		boolean overList = !PopupMenu.isOpen() && isMouseOver(mouseX, mouseY);
		Component tooltip = null;
		int y = getY() + 2 - (int) scroll;
		for (Row row : rows) {
			int height = rowHeight(row);
			if (y + height > getY() && y < getBottom()) {
				boolean hovered = overList && mouseY >= y && mouseY < y + height;
				Component hint = renderRow(graphics, row, y, hovered, mouseX, mouseY);
				if (hint != null) tooltip = hint;
			}
			y += height;
		}
		graphics.disableScissor();
		if (maxScroll() > 0) {
			int barHeight = Math.max(16, height * height / contentHeight());
			int barY = getY() + (int) ((height - barHeight) * (scroll / maxScroll()));
			graphics.fill(getRight() - 3, getY(), getRight() - 1, getBottom(), 0x30FFFFFF);
			graphics.fill(getRight() - 3, barY, getRight() - 1, barY + barHeight, Ui.ACCENT);
		}
		if (tooltip != null) Gfx.tooltip(graphics, font, font.split(tooltip, 200), mouseX, mouseY);
	}

	private Component renderRow(GuiGraphics graphics, Row row, int y, boolean hovered, int mouseX, int mouseY) {
		int left = getX() + 4;
		if (row instanceof Header header) {
			String title = header.text().getString().toUpperCase(Locale.ROOT);
			if (header.toggle() != null) title = (header.collapsed() ? "▶ " : "▼ ") + title;
			int color = hovered && header.toggle() != null ? Ui.TEXT : Ui.TEXT_DIM;
			graphics.drawString(font, title, left, y + 6, color, false);
			return null;
		}
		if (row instanceof Note note) {
			int lineY = y + 3;
			for (FormattedCharSequence line : font.split(note.text(), textWidth())) {
				graphics.drawString(font, line, left, lineY, 0xFFC0C0C0, false);
				lineY += font.lineHeight;
			}
			return null;
		}
		if (row instanceof Card card) return renderCard(graphics, card, y, hovered, mouseX, mouseY);
		Person person = (Person) row;
		if (hovered) graphics.fill(getX() + 1, y, innerRight(), y + PERSON_HEIGHT, Ui.HOVER);
		int avatarY = y + (PERSON_HEIGHT - AVATAR) / 2;
		drawAvatar(graphics, person.steamId(), person.face(), left, avatarY, AVATAR, person.dotColor());
		int textLeft = left + AVATAR + 5;
		int textRight = innerRight() - 4;
		Component tooltip = null;
		Action action = person.action();
		if (action != null) {
			Bounds button = actionBounds(action, y, PERSON_HEIGHT, BUTTON_HEIGHT);
			boolean overButton = hovered && button.contains(mouseX, mouseY);
			Ui.button(graphics, font, action.label(), button.x(), button.y(), button.width(), button.height(), action.active(), overButton);
			if (overButton) tooltip = action.tooltip();
			textRight = button.x() - 4;
		}
		int maxText = textRight - textLeft;
		graphics.drawString(font, Gfx.fit(font, person.name(), maxText), textLeft, y + 2, Ui.TEXT, false);
		graphics.drawString(font, Gfx.fit(font, person.detail(), maxText), textLeft, y + 12, Ui.TEXT_DIM, false);
		if (tooltip == null && hovered) tooltip = rowTooltip(person.name(), person.detail(), person.tooltip(), maxText);
		return tooltip;
	}

	private Component renderCard(GuiGraphics graphics, Card card, int y, boolean hovered, int mouseX, int mouseY) {
		int left = getX() + 2;
		int right = innerRight() - 1;
		int bottom = y + CARD_HEIGHT;
		graphics.fill(left, y, right, bottom, hovered ? 0x90203A38 : 0x90142625);
		Gfx.outline(graphics, left, y, right - left, CARD_HEIGHT, hovered ? 0x803FB8AF : 0x40FFFFFF);
		graphics.fill(left, y, left + 2, bottom, Ui.ACCENT);
		int avatarX = left + 7;
		drawAvatar(graphics, card.steamId(), null, avatarX, y + (CARD_HEIGHT - CARD_AVATAR) / 2, CARD_AVATAR, card.dotColor());
		int textLeft = avatarX + CARD_AVATAR + 7;
		int textRight = right - 6;
		Component tooltip = null;
		Action action = card.action();
		if (action != null) {
			Bounds button = cardButton(action, y);
			boolean overButton = hovered && button.contains(mouseX, mouseY);
			Ui.button(graphics, font, action.label(), button.x(), button.y(), button.width(), button.height(), action.active(), overButton,
					Ui.Look.PRIMARY);
			if (overButton) tooltip = action.tooltip();
			textRight = button.x() - 6;
		}
		int maxText = textRight - textLeft;
		graphics.drawString(font, Gfx.fit(font, card.name(), maxText), textLeft, y + 5, Ui.TEXT);
		graphics.drawString(font, Gfx.fit(font, card.status(), maxText), textLeft, y + 16, 0xFFB8D8D5, false);
		if (card.extra() != null) graphics.drawString(font, Gfx.fit(font, card.extra(), maxText), textLeft, y + 27, Ui.TEXT_DIM, false);
		if (tooltip == null && hovered) tooltip = rowTooltip(card.name(), card.status(), card.tooltip(), maxText);
		return tooltip;
	}

	private void drawAvatar(GuiGraphics graphics, long steamId, PlayerSkin face, int x, int y, int size, int dotColor) {
		if (steamId != 0) {
			SteamPeople.drawAvatar(graphics, steamId, x, y, size);
		} else if (face != null) {
			PlayerFaceRenderer.draw(graphics, face, x, y, size);
		}
		if (dotColor == 0) return;
		graphics.fill(x + size - 3, y + size - 3, x + size + 1, y + size + 1, 0xFF000000);
		graphics.fill(x + size - 2, y + size - 2, x + size, y + size, dotColor);
	}

	private Component rowTooltip(Component name, Component detail, Component extra, int maxText) {
		if (extra != null) return name.copy().append("\n").append(extra);
		if (font.width(name) > maxText || font.width(detail) > maxText) return name.copy().append("\n").append(detail);
		return null;
	}

	private Bounds actionBounds(Action action, int y, int rowHeight, int buttonHeight) {
		int width = font.width(action.label()) + 10;
		return new Bounds(innerRight() - 4 - width, y + (rowHeight - buttonHeight) / 2, width, buttonHeight);
	}

	private Bounds cardButton(Action action, int y) {
		int width = Math.max(56, font.width(action.label()) + 20);
		return new Bounds(innerRight() - 8 - width, y + (CARD_HEIGHT - CARD_BUTTON_HEIGHT) / 2, width, CARD_BUTTON_HEIGHT);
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
		if (PopupMenu.consumeClick(mouseX, mouseY)) {
			refresh();
			return true;
		}
		if (!active || !visible || !super.isMouseOver(mouseX, mouseY)) return false;
		int y = getY() + 2 - (int) scroll;
		for (Row row : rows) {
			int height = rowHeight(row);
			if (mouseY >= y && mouseY < y + height) return clickRow(row, y, mouseX, mouseY, button);
			y += height;
		}
		return true;
	}

	private boolean clickRow(Row row, int y, double mouseX, double mouseY, int button) {
		if (row instanceof Header header && button == InputConstants.MOUSE_BUTTON_LEFT && header.toggle() != null) {
			Gfx.playClick();
			header.toggle().run();
			refresh();
			return true;
		}
		List<PopupMenu.Item> menu;
		Action action;
		Bounds bounds;
		if (row instanceof Person person) {
			menu = person.menu();
			action = person.action();
			bounds = action == null ? null : actionBounds(action, y, PERSON_HEIGHT, BUTTON_HEIGHT);
		} else if (row instanceof Card card) {
			menu = card.menu();
			action = card.action();
			bounds = action == null ? null : cardButton(action, y);
		} else {
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_RIGHT && !menu.isEmpty()) {
			PopupMenu.show(font, menu, (int) mouseX, (int) mouseY);
			return true;
		}
		if (button != InputConstants.MOUSE_BUTTON_LEFT || action == null || !action.active() || !bounds.contains(mouseX, mouseY)) return true;
		Gfx.playClick();
		action.onPress().run();
		refresh();
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!super.isMouseOver(mouseX, mouseY)) return false;
		PopupMenu.close();
		scroll = Mth.clamp(scroll - scrollY * PERSON_HEIGHT, 0, maxScroll());
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, getMessage());
	}
}
