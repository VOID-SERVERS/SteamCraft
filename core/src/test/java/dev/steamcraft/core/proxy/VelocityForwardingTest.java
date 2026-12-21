package dev.steamcraft.core.proxy;

import dev.steamcraft.core.identity.PlayerUuids;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VelocityForwardingTest {
	static final byte[] SECRET = VelocityForwarding.secret("correct horse battery staple\n");
	static final long STEAM_ID = 76561198000000002L;

	static VelocityForwarding.Player steamPlayer() {
		return new VelocityForwarding.Player("203.0.113.7", PlayerUuids.fromSteam(STEAM_ID), "Guest", Arrays.asList(
				new VelocityForwarding.Property("textures", "abc", "sig"),
				new VelocityForwarding.Property(VelocityForwarding.STEAM_ID_PROPERTY, Long.toUnsignedString(STEAM_ID), null)));
	}

	@Test
	void readsWhatTheProxySigned() {
		VelocityForwarding.Player read = VelocityForwarding.read(VelocityForwarding.write(steamPlayer(), SECRET, 1), SECRET);
		assertEquals("203.0.113.7", read.address);
		assertEquals(PlayerUuids.fromSteam(STEAM_ID), read.uuid);
		assertEquals("Guest", read.name);
		assertEquals(STEAM_ID, read.steamId());
		assertEquals(1, read.propertiesWithoutSteamId().size());
		assertEquals("sig", read.propertiesWithoutSteamId().get(0).signature);
	}

	@Test
	void newerVersionsWithTrailingDataAreAccepted() {
		byte[] data = VelocityForwarding.write(steamPlayer(), SECRET, 4);
		assertEquals("Guest", VelocityForwarding.read(data, SECRET).name);
	}

	@Test
	void wrongSecretIsRefused() {
		byte[] data = VelocityForwarding.write(steamPlayer(), VelocityForwarding.secret("another secret"), 1);
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.read(data, SECRET));
		assertTrue(e.getMessage().contains("secret"));
	}

	@Test
	void tamperedDataIsRefused() {
		byte[] data = VelocityForwarding.write(steamPlayer(), SECRET, 1);
		data[data.length - 3] ^= 1;
		assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.read(data, SECRET));
	}

	@Test
	void directConnectionsAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.read(null, SECRET));
		assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.read(new byte[10], SECRET));
	}

	@Test
	void mojangPlayersHaveNoSteamId() {
		VelocityForwarding.Player mojang = new VelocityForwarding.Player("198.51.100.1",
				UUID.randomUUID(), "Notch", Collections.emptyList());
		assertNull(VelocityForwarding.read(VelocityForwarding.write(mojang, SECRET, 1), SECRET).steamId());
	}

	@Test
	void requestAsksForTheBasicVersion() {
		assertArrayEquals(new byte[]{1}, VelocityForwarding.request());
	}
}
