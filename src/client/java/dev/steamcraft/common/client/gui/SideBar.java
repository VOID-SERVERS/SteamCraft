package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.SteamPeople;
import dev.steamcraft.core.steam.SteamClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class SideBar extends AbstractWidget {
	static final int WIDTH = 100;
	static final int NARROW_WIDTH = 24;
	static final int FOOTER_HEIGHT = 28;
	private static final int TITLE_HEIGHT = 22;
	private static final int ENTRY_HEIGHT = 20;
	private static final int ACCOUNT_HEIGHT = 26;
	private static final int AVATAR = 16;

	record Entry(Tab tab, String icon) {
	}

	private final Font font;
	private final List<Entry> entries;
	private final Supplier<Tab> current;
	private final Consumer<Tab> select;
	private final Runnable openProfile;
	private boolean narrow;

	SideBar(Font font, List<Entry> entries, Supplier<Tab> current, Consumer<Tab> select, Runnable openProfile) {
		super(0, 0, WIDTH, 100, Component.translatable("steamcraft.screen.title"));
		this.font = font;
		this.entries = entries;
		this.current = current;
		this.select = select;
		this.openProfile = openProfile;
	}

	void setNarrow(boolean narrow) {
		this.narrow = narrow;
	}

	private int entriesTop() {
		return getY() + (narrow ? 4 : TITLE_HEIGHT);
	}

	private int accountTop() {
		return getBottom() - FOOTER_HEIGHT - ACCOUNT_HEIGHT;
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		Ui.panel(graphics, getX(), getY(), getWidth(), getHeight());
		if (!narrow) graphics.drawString(font, getMessage(), getX() + 7, getY() + 7, 0xFFFFFFFF);
		Component tooltip = null;
		int y = entriesTop();
		for (Entry entry : entries) {
			boolean selected = entry.tab() == current.get();
			boolean hovered = isMouseOver(mouseX, mouseY) && mouseY >= y && mouseY < y + ENTRY_HEIGHT;
			if (selected) {
				graphics.fill(getX() + 1, y, getRight() - 1, y + ENTRY_HEIGHT, Ui.SELECTED);
				graphics.fill(getX() + 1, y, getX() + 3, y + ENTRY_HEIGHT, Ui.ACCENT);
			} else if (hovered) {
				graphics.fill(getX() + 1, y, getRight() - 1, y + ENTRY_HEIGHT, Ui.HOVER);
			}
			int color = selected || hovered ? Ui.TEXT : 0xFFB0B0B0;
			if (narrow) {
				graphics.drawCenteredString(font, entry.icon(), getX() + getWidth() / 2, y + 6, color);
				if (hovered) tooltip = entry.tab().getTabTitle();
			} else {
				graphics.drawString(font, entry.icon(), getX() + 8, y + 6, color);
				graphics.drawString(font, Gfx.fit(font, entry.tab().getTabTitle(), getWidth() - 30), getX() + 22, y + 6, color);
			}
			y += ENTRY_HEIGHT;
		}
		Component accountTooltip = renderAccount(graphics, mouseX, mouseY);
		if (accountTooltip != null) tooltip = accountTooltip;
		if (tooltip != null) Gfx.tooltip(graphics, font, font.split(tooltip, 200), mouseX, mouseY);
	}

	private Component renderAccount(GuiGraphics graphics, int mouseX, int mouseY) {
		int top = accountTop();
		boolean hovered = isMouseOver(mouseX, mouseY) && mouseY >= top && mouseY < top + ACCOUNT_HEIGHT;
		if (hovered && steamOn()) graphics.fill(getX() + 1, top, getRight() - 1, top + ACCOUNT_HEIGHT, Ui.HOVER);
		graphics.fill(getX() + 4, top - 1, getRight() - 4, top, 0x30FFFFFF);
		SteamClient steam = SteamRuntime.client();
		String name = steam != null ? SteamPeople.personaName(steam.localSteamId()) : null;
		int avatarX = narrow ? getX() + (getWidth() - AVATAR) / 2 : getX() + 6;
		int avatarY = top + (ACCOUNT_HEIGHT - AVATAR) / 2;
		if (steam != null) {
			SteamPeople.drawAvatar(graphics, steam.localSteamId(), avatarX, avatarY, AVATAR);
		} else {
			graphics.fill(avatarX, avatarY, avatarX + AVATAR, avatarY + AVATAR, 0xFF3A3F47);
		}
		int dot = steam != null ? FriendRows.GREEN : FriendRows.GREY;
		graphics.fill(avatarX + AVATAR - 3, avatarY + AVATAR - 3, avatarX + AVATAR + 1, avatarY + AVATAR + 1, 0xFF000000);
		graphics.fill(avatarX + AVATAR - 2, avatarY + AVATAR - 2, avatarX + AVATAR, avatarY + AVATAR, dot);
		Component title = steam == null ? Component.translatable("steamcraft.steam_off")
				: Component.literal(name != null ? name : "...");
		Component state = Component.translatable(steam != null ? "steamcraft.sidebar.steam_on" : "steamcraft.sidebar.steam_off_hint");
		if (narrow) return hovered ? title.copy().append("\n").append(state) : null;
		int textLeft = avatarX + AVATAR + 5;
		int textWidth = getRight() - 4 - textLeft;
		graphics.drawString(font, Gfx.fit(font, title, textWidth), textLeft, top + 4, 0xFFFFFFFF, false);
		graphics.drawString(font, Gfx.fit(font, state, textWidth), textLeft, top + 14, 0xFF9A9A9A, false);
		return hovered && steam != null ? Component.translatable("steamcraft.sidebar.open_profile") : null;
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
		if (!active || !visible || !isMouseOver(mouseX, mouseY) || button != InputConstants.MOUSE_BUTTON_LEFT) return false;
		int y = entriesTop();
		for (Entry entry : entries) {
			if (mouseY >= y && mouseY < y + ENTRY_HEIGHT) {
				if (entry.tab() != current.get()) {
					Gfx.playClick();
					select.accept(entry.tab());
				}
				return true;
			}
			y += ENTRY_HEIGHT;
		}
		int top = accountTop();
		if (mouseY >= top && mouseY < top + ACCOUNT_HEIGHT && steamOn()) {
			Gfx.playClick();
			openProfile.run();
		}
		return true;
	}

	private static boolean steamOn() {
		return SteamRuntime.client() != null;
	}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return super.isMouseOver(mouseX, mouseY) && mouseY < getBottom() - FOOTER_HEIGHT;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, getMessage());
	}
}
