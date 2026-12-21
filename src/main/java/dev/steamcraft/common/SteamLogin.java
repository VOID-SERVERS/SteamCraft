package dev.steamcraft.common;

import com.mojang.authlib.GameProfile;
import dev.steamcraft.core.Log;
import dev.steamcraft.core.auth.AuthProtocol;
import dev.steamcraft.core.auth.LoginGate;
import dev.steamcraft.common.mixin.ConnectionAccessor;
import dev.steamcraft.core.identity.PlayerUuids;
import dev.steamcraft.core.identity.SteamIds;
import dev.steamcraft.core.proxy.VelocityForwarding;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class SteamLogin {
	public static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath(AuthProtocol.NAMESPACE, AuthProtocol.PATH);
	public static final ResourceLocation PROXY_CHANNEL = ResourceLocation.fromNamespaceAndPath(VelocityForwarding.CHANNEL_NAMESPACE, VelocityForwarding.CHANNEL_PATH);
	public static final List<ResourceLocation> CHANNELS = List.of(CHANNEL, PROXY_CHANNEL);
	private static final String PROXY_ONLY = "This server only accepts players through its proxy.";

	public record Query(ResourceLocation channel, byte[] data) {
	}

	private SteamLogin() {
	}

	public static Query start(SteamLoginHandler handler) {
		SteamCraftServer context = SteamCraftServer.current();
		if (context == null) return null;
		Connection connection = handler.steamcraft$connection();
		if (!context.isSteamLogin(connection)) return null;
		handler.steamcraft$setPending(true);
		if (context.behindProxy()) return new Query(PROXY_CHANNEL, VelocityForwarding.request());
		return new Query(CHANNEL, AuthProtocol.newRequest());
	}

	public static CompletableFuture<Void> answered(MinecraftServer server, SteamLoginHandler handler, byte[] response) {
		SteamCraftServer context = SteamCraftServer.current();
		if (context == null) return CompletableFuture.completedFuture(null);
		if (context.behindProxy()) return CompletableFuture.runAsync(() -> forwarded(handler, context, response), server);
		LoginGate.Attempt attempt = attempt(handler, context, response);
		return context.gate().decide(attempt)
				.exceptionally(error -> {
					Log.warn("Login decision failed", error);
					return null;
				})
				.thenAcceptAsync(outcome -> apply(server, handler, context, outcome), server);
	}

	public static void loginDisconnected(SteamLoginHandler handler) {
		SteamCraftServer context = SteamCraftServer.current();
		Long steamId = handler.steamcraft$steamId();
		if (context == null || steamId == null) return;
		GameProfile profile = handler.steamcraft$authenticatedProfile();
		if (profile != null) context.sessions().remove(Profiles.id(profile));
		if (context.validator() != null) context.validator().endSession(steamId);
	}

	public static void joined(ServerPlayer player) {
		SteamCraftServer context = SteamCraftServer.current();
		if (context == null) return;
		Long steamId = context.sessions().steamId(player.getUUID());
		if (steamId == null) return;
		String name = Profiles.name(player.getGameProfile());
		if (!context.gate().joined(name, steamId)) player.connection.disconnect(Component.literal(LoginGate.nameTaken(name)));
	}

	public static void left(ServerPlayer player) {
		SteamCraftServer context = SteamCraftServer.current();
		if (context == null) return;
		Long steamId = context.sessions().remove(player.getUUID());
		if (steamId != null && context.validator() != null) context.validator().endSession(steamId);
	}

	private static LoginGate.Attempt attempt(SteamLoginHandler handler, SteamCraftServer context, byte[] response) {
		LoginGate.Attempt attempt = new LoginGate.Attempt();
		attempt.requestedName = handler.steamcraft$requestedUsername() != null
				? handler.steamcraft$requestedUsername()
				: Profiles.name(handler.steamcraft$authenticatedProfile());
		attempt.tunnelSteamId = context.tunnelSteamId(handler.steamcraft$connection());
		if (response != null) {
			try {
				attempt.answer = AuthProtocol.decodeResponse(response);
			} catch (IllegalArgumentException e) {
				attempt.answer = AuthProtocol.Response.failure(AuthProtocol.Status.ERROR);
			}
		}
		return attempt;
	}

	private static void forwarded(SteamLoginHandler handler, SteamCraftServer context, byte[] response) {
		if (context.proxySecret() == null) {
			Log.warn("Refused a login: proxy.enabled is true but proxy.velocitySecret is empty");
			deny(handler, PROXY_ONLY);
			return;
		}
		VelocityForwarding.Player player;
		Long steamId;
		try {
			player = VelocityForwarding.read(response, context.proxySecret());
			steamId = player.steamId();
		} catch (IllegalArgumentException e) {
			Log.warn("Refused a login from " + handler.steamcraft$connection().getRemoteAddress() + ": " + e.getMessage());
			deny(handler, PROXY_ONLY);
			return;
		}
		if (steamId != null && !PlayerUuids.fromSteam(steamId).equals(player.uuid)) {
			Log.warn("Refused " + player.name + ": the proxy sent a UUID that does not belong to SteamID " + SteamIds.format(steamId));
			deny(handler, PROXY_ONLY);
			return;
		}
		Connection connection = handler.steamcraft$connection();
		int port = connection.getRemoteAddress() instanceof InetSocketAddress inet ? inet.getPort() : 0;
		((ConnectionAccessor) connection).steamcraft$setAddress(new InetSocketAddress(player.address, port));
		handler.steamcraft$replaceProfile(Profiles.create(player.uuid, player.name, player.propertiesWithoutSteamId()));
		if (steamId != null) {
			handler.steamcraft$setSteamId(steamId);
			context.sessions().put(player.uuid, steamId);
			Log.info("Proxy forwarded " + player.name + " as Steam " + SteamIds.format(steamId) + " (UUID " + player.uuid + ")");
		} else {
			Log.info("Proxy forwarded " + player.name + " (UUID " + player.uuid + ") without a Steam account");
		}
		handler.steamcraft$setPending(false);
	}

	private static void deny(SteamLoginHandler handler, String reason) {
		handler.steamcraft$deny();
		((ServerLoginPacketListenerImpl) handler).disconnect(Component.literal(reason));
	}

	private static void apply(MinecraftServer server, SteamLoginHandler handler, SteamCraftServer context, LoginGate.Outcome outcome) {
		String denyReason = outcome == null ? "SteamCraft could not check your login." : outcome.denyReason;
		if (denyReason == null) {
			ServerPlayer other = server.getPlayerList().getPlayerByName(outcome.name);
			if (other != null && !other.getUUID().equals(outcome.uuid)) {
				denyReason = "The name " + outcome.name + " is already in use on this server.";
				context.gate().endSession(outcome.steamId);
			}
		}
		if (denyReason != null) {
			deny(handler, denyReason);
			return;
		}
		handler.steamcraft$replaceProfile(new GameProfile(outcome.uuid, outcome.name));
		handler.steamcraft$setSteamId(outcome.steamId);
		context.sessions().put(outcome.uuid, outcome.steamId);
		Log.info("Steam verified " + outcome.name + " as " + SteamIds.format(outcome.steamId) + " (UUID " + outcome.uuid + ")");
		handler.steamcraft$setPending(false);
	}
}
