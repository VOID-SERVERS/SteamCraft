package dev.steamcraft.common.client;

import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.core.identity.SteamIds;
import dev.steamcraft.core.steam.SteamClient;
import net.minecraft.client.Minecraft;
//? if >=26.3 {
/*import com.mojang.blaze3d.Blaze3D;
import java.net.URI;
*///?} else {
import net.minecraft.Util;
//?}

public final class SteamOverlay {
	private SteamOverlay() {
	}

	public static void openProfile(long steamId) {
		open(false, steamId, "steam://url/SteamIDPage/" + SteamIds.format(steamId));
	}

	public static void openChat(long steamId) {
		open(true, steamId, "steam://friends/message/" + SteamIds.format(steamId));
	}

	private static void open(boolean chat, long steamId, String steamUri) {
		SteamClient steam = SteamRuntime.client();
		if (steam == null) {
			openUri(steamUri);
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		steam.openOverlayToUser(chat, steamId).whenComplete((shown, error) -> {
			if (shown == null || !shown) minecraft.execute(() -> openUri(steamUri));
		});
	}

	private static void openUri(String uri) {
		//? if >=26.3 {
		/*Blaze3D.openUri(URI.create(uri));
		*///?} else {
		Util.getPlatform().openUri(uri);
		//?}
	}
}
