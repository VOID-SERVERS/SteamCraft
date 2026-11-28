package dev.steamcraft.common.client.gui;

import dev.steamcraft.common.SteamCraftServer;
import dev.steamcraft.common.client.CoopHosting;
import dev.steamcraft.common.client.PresencePublisher;
import dev.steamcraft.common.client.SteamJoin;
import dev.steamcraft.common.client.SteamOverlay;
import dev.steamcraft.common.client.SteamPeople;
import dev.steamcraft.core.identity.SteamIds;
import dev.steamcraft.core.steam.SteamFriend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class FriendMenu {
	private FriendMenu() {
	}

	static List<PopupMenu.Item> of(Screen screen, long steamId, String name, boolean inMyWorld, List<PopupMenu.Item> worldActions) {
		List<PopupMenu.Item> items = new ArrayList<>();
		if (steamId == 0) {
			items.addAll(worldActions);
			return items;
		}
		SteamFriend friend = SteamPeople.friend(steamId);
		items.add(new PopupMenu.Item(Component.translatable("steamcraft.menu.profile"), () -> SteamOverlay.openProfile(steamId)));
		if (friend != null) items.add(new PopupMenu.Item(Component.translatable("steamcraft.menu.message"), () -> SteamOverlay.openChat(steamId)));
		items.add(PopupMenu.Item.SEPARATOR);
		Long joinedHost = PresencePublisher.currentHost();
		if (friend != null && friend.hosting != null && (joinedHost == null || joinedHost != steamId)) {
			items.add(new PopupMenu.Item(Component.translatable("steamcraft.menu.join"), () -> SteamJoin.join(screen, steamId, name)));
		}
		SteamCraftServer host = CoopHosting.hostedWorld();
		if (!inMyWorld && host != null && host.isHostingOverSteam()) {
			items.add(new PopupMenu.Item(Component.translatable("steamcraft.menu.invite"), () -> invite(host, steamId, name)));
		}
		items.add(PopupMenu.Item.SEPARATOR);
		items.addAll(worldActions);
		items.add(PopupMenu.Item.SEPARATOR);
		items.add(new PopupMenu.Item(Component.translatable("steamcraft.menu.copy_id"),
				() -> Minecraft.getInstance().keyboardHandler.setClipboard(SteamIds.format(steamId))));
		return items;
	}

	static void invite(SteamCraftServer host, long steamId, String name) {
		if (host.invite(steamId)) return;
		SystemToast.add(KnockToast.toasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
				Component.translatable("steamcraft.panel.invite.failed"), Component.literal(name));
	}
}
