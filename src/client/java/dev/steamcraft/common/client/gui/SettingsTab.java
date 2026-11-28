package dev.steamcraft.common.client.gui;

import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.core.config.CoopAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
//? if >=26.2 {
/*import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
*///?}
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

final class SettingsTab implements Tab {
	//? if >=26.2
	/*private static final Layout EMPTY_LAYOUT = new GridLayout();*/
	private static final int MAX_WIDTH = 360;

	private final SettingsList list;

	SettingsTab() {
		list = new SettingsList(Minecraft.getInstance().font, List.of(
				new SettingsList.Section(Component.translatable("steamcraft.settings.section.account")),
				new SettingsList.Account(),
				new SettingsList.Section(Component.translatable("steamcraft.settings.section.coop")),
				new SettingsList.Option(Component.translatable("steamcraft.settings.access"),
						Component.translatable("steamcraft.settings.access.note"),
						new SettingsList.Choice<>(List.of(CoopAccess.values()), FriendRows::access, () -> SteamRuntime.config().coop.access, value -> {
							SteamRuntime.config().coop.access = value;
							SteamRuntime.saveConfig();
						})),
				new SettingsList.Option(Component.translatable("steamcraft.settings.show_world_name"),
						Component.translatable("steamcraft.settings.show_world_name.note"),
						new SettingsList.Toggle(() -> SteamRuntime.config().presence.showWorldName, value -> {
							SteamRuntime.config().presence.showWorldName = value;
							SteamRuntime.saveConfig();
						})),
				new SettingsList.Section(Component.translatable("steamcraft.settings.section.ui")),
				new SettingsList.Option(Component.translatable("steamcraft.settings.parallax"),
						Component.translatable("steamcraft.settings.parallax.note"),
						new SettingsList.Toggle(() -> SteamRuntime.config().ui.backgroundParallax, value -> {
							SteamRuntime.config().ui.backgroundParallax = value;
							SteamRuntime.saveConfig();
						}))
		));
	}

	@Override
	public Component getTabTitle() {
		return Component.translatable("steamcraft.tab.settings");
	}

	//? if >=1.21.6 {
	/*@Override
	public Component getTabExtraNarration() {
		return Component.empty();
	}
	*///?}

	//? if >=26.2 {
	/*@Override
	public Layout getLayout() {
		return EMPTY_LAYOUT;
	}
	*///?}

	@Override
	public void visitChildren(Consumer<AbstractWidget> visitor) {
		visitor.accept(list);
	}

	@Override
	public void doLayout(ScreenRectangle area) {
		int width = Math.min(MAX_WIDTH, area.width() - 12);
		list.setRectangle(width, area.height() - 12, area.left() + (area.width() - width) / 2, area.top() + 6);
	}
}
