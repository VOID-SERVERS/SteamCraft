package dev.steamcraft.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.player.GameProfileRequestEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.InboundConnection;
import com.velocitypowered.api.proxy.LoginPhaseConnection;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.util.GameProfile;
import dev.steamcraft.core.Log;
import dev.steamcraft.core.access.NameClaims;
import dev.steamcraft.core.auth.ActiveSessions;
import dev.steamcraft.core.auth.AuthProtocol;
import dev.steamcraft.core.auth.LoginGate;
import dev.steamcraft.core.auth.TicketValidator;
import dev.steamcraft.core.config.SteamCraftConfig;
import dev.steamcraft.core.identity.PlayerUuids;
import dev.steamcraft.core.identity.SteamIds;
import dev.steamcraft.core.proxy.VelocityForwarding;
import dev.steamcraft.core.steam.SteamServer;
import dev.steamcraft.core.steam.SteamUnavailableException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class SteamCraftVelocity {
	private static final MinecraftChannelIdentifier CHANNEL = MinecraftChannelIdentifier.create(AuthProtocol.NAMESPACE, AuthProtocol.PATH);
	private static final long PENDING_MILLIS = TimeUnit.MINUTES.toMillis(2);

	private record Pending(long startedAt, CompletableFuture<LoginGate.Outcome> outcome) {
	}

	private final ProxyServer proxy;
	private final Logger logger;
	private final Path dataDirectory;
	private final Map<String, Pending> pending = new ConcurrentHashMap<>();
	private final ActiveSessions sessions = new ActiveSessions();
	private SteamServer steamServer;
	private LoginGate gate;
	private boolean active;

	@Inject
	public SteamCraftVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
		this.proxy = proxy;
		this.logger = logger;
		this.dataDirectory = dataDirectory;
	}

	@Subscribe
	public void onInitialize(ProxyInitializeEvent event) {
		Log.setSink(new Log.Sink() {
			@Override
			public void info(String message) {
				logger.info(message);
			}

			@Override
			public void warn(String message, Throwable error) {
				logger.warn(message, error);
			}

			@Override
			public void debug(String message) {
				logger.debug(message);
			}
		});
		if (proxy.getConfiguration().isOnlineMode()) {
			logger.info("online-mode is on in velocity.toml, players sign in with Mojang and SteamCraft stays out of the way");
			return;
		}
		try {
			Files.createDirectories(dataDirectory);
		} catch (IOException e) {
			logger.warn("Could not create {}", dataDirectory, e);
		}
		SteamCraftConfig config = SteamCraftConfig.load(dataDirectory.resolve("config.json"));
		try {
			steamServer = SteamServer.start(dataDirectory.resolve("natives"), config.steamAppId, proxy.getBoundAddress().getPort(),
					config.auth.ticketTimeoutSeconds);
		} catch (SteamUnavailableException | RuntimeException e) {
			logger.warn("Could not log on to Steam as a game server: {}. Install Steam or SteamCMD (steamclient) on this machine;"
					+ " until then every login is refused.", e.getMessage());
		}
		TicketValidator validator = steamServer != null ? steamServer.validator() : null;
		if (validator != null) validator.setRevocationListener(this::onSessionRevoked);
		gate = new LoginGate(new NameClaims(dataDirectory.resolve("names.json")), validator);
		active = true;
		logger.info("Players sign in through Steam. Use modern player info forwarding and put the same forwarding secret into"
				+ " proxy.velocitySecret of config/steamcraft.json on every backend with SteamCraft.");
	}

	@Subscribe
	public void onShutdown(ProxyShutdownEvent event) {
		if (steamServer != null) steamServer.shutdown();
	}

	@Subscribe
	public void onPreLogin(PreLoginEvent event) {
		if (!active || !event.getResult().isAllowed() || !(event.getConnection() instanceof LoginPhaseConnection connection)) return;
		forgetStale();
		CompletableFuture<LoginGate.Outcome> outcome = new CompletableFuture<>();
		pending.put(key(connection, event.getUsername()), new Pending(System.currentTimeMillis(), outcome));
		String name = event.getUsername();
		connection.sendLoginPluginMessage(CHANNEL, AuthProtocol.newRequest(), response -> decide(name, response, outcome));
		event.setResult(PreLoginEvent.PreLoginComponentResult.forceOfflineMode());
	}

	private void decide(String name, byte[] response, CompletableFuture<LoginGate.Outcome> outcome) {
		LoginGate.Attempt attempt = new LoginGate.Attempt();
		attempt.requestedName = name;
		if (response != null) {
			try {
				attempt.answer = AuthProtocol.decodeResponse(response);
			} catch (IllegalArgumentException e) {
				attempt.answer = AuthProtocol.Response.failure(AuthProtocol.Status.ERROR);
			}
		}
		gate.decide(attempt).whenComplete((result, error) -> {
			if (error != null) logger.warn("Login decision failed", error);
			outcome.complete(result);
		});
	}

	@Subscribe
	public EventTask onGameProfileRequest(GameProfileRequestEvent event) {
		Pending login = pending.get(key(event.getConnection(), event.getUsername()));
		if (login == null) return null;
		return EventTask.resumeWhenComplete(login.outcome().thenAccept(outcome -> {
			if (outcome == null || !outcome.allowed) return;
			GameProfile.Property steamId = new GameProfile.Property(VelocityForwarding.STEAM_ID_PROPERTY, Long.toUnsignedString(outcome.steamId), "");
			event.setGameProfile(new GameProfile(outcome.uuid, outcome.name, List.of(steamId)));
		}));
	}

	@Subscribe
	public void onLogin(LoginEvent event) {
		Player player = event.getPlayer();
		Pending login = pending.remove(key(player, player.getUsername()));
		if (login == null) return;
		LoginGate.Outcome outcome = login.outcome().getNow(null);
		if (outcome != null && outcome.allowed) {
			sessions.put(outcome.uuid, outcome.steamId);
			logger.info("Steam verified {} as {} (UUID {})", outcome.name, SteamIds.format(outcome.steamId), outcome.uuid);
			return;
		}
		String reason = outcome == null ? "SteamCraft could not check your login." : outcome.denyReason;
		event.setResult(ResultedEvent.ComponentResult.denied(Component.text(reason, NamedTextColor.RED)));
	}

	@Subscribe
	public void onPostLogin(PostLoginEvent event) {
		Player player = event.getPlayer();
		Long steamId = sessions.steamId(player.getUniqueId());
		if (steamId == null || gate.joined(player.getUsername(), steamId)) return;
		player.disconnect(Component.text(LoginGate.nameTaken(player.getUsername()), NamedTextColor.RED));
	}

	@Subscribe
	public void onDisconnect(DisconnectEvent event) {
		Player player = event.getPlayer();
		pending.remove(key(player, player.getUsername()));
		Long steamId = sessions.remove(player.getUniqueId());
		if (steamId != null && gate != null) gate.endSession(steamId);
	}

	private void onSessionRevoked(long steamId, String reason) {
		UUID uuid = PlayerUuids.fromSteam(steamId);
		Long known = sessions.steamId(uuid);
		if (known == null || known != steamId) return;
		proxy.getPlayer(uuid).ifPresent(player -> {
			logger.info("{} (Steam {}) disconnected by Steam: {}", player.getUsername(), SteamIds.format(steamId), reason);
			player.disconnect(Component.text(reason, NamedTextColor.RED));
		});
	}

	private void forgetStale() {
		long now = System.currentTimeMillis();
		pending.values().removeIf(login -> now - login.startedAt() > PENDING_MILLIS);
	}

	private static String key(InboundConnection connection, String username) {
		return connection.getRemoteAddress() + "|" + username.toLowerCase(Locale.ROOT);
	}
}
