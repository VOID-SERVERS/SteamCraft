package dev.steamcraft.core.proxy;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class VelocityForwarding {
	public static final String CHANNEL_NAMESPACE = "velocity";
	public static final String CHANNEL_PATH = "player_info";
	public static final String STEAM_ID_PROPERTY = "steamcraft:steam_id";
	static final int MODERN_DEFAULT = 1;
	private static final int SIGNATURE_BYTES = 32;
	private static final int MAX_STRING_BYTES = 32767 * 3;
	private static final int MAX_PROPERTIES = 64;
	private static final String HMAC = "HmacSHA256";

	public static final class Property {
		public final String name;
		public final String value;
		public final String signature;

		public Property(String name, String value, String signature) {
			this.name = name;
			this.value = value;
			this.signature = signature;
		}
	}

	public static final class Player {
		public final String address;
		public final UUID uuid;
		public final String name;
		public final List<Property> properties;

		public Player(String address, UUID uuid, String name, List<Property> properties) {
			this.address = address;
			this.uuid = uuid;
			this.name = name;
			this.properties = Collections.unmodifiableList(new ArrayList<>(properties));
		}

		public Long steamId() {
			for (Property property : properties) {
				if (!STEAM_ID_PROPERTY.equals(property.name)) continue;
				try {
					return Long.parseUnsignedLong(property.value);
				} catch (NumberFormatException e) {
					throw new IllegalArgumentException("The proxy sent a malformed SteamID");
				}
			}
			return null;
		}

		public List<Property> propertiesWithoutSteamId() {
			List<Property> kept = new ArrayList<>();
			for (Property property : properties) {
				if (!STEAM_ID_PROPERTY.equals(property.name)) kept.add(property);
			}
			return kept;
		}
	}

	private VelocityForwarding() {
	}

	public static byte[] request() {
		return new byte[]{(byte) MODERN_DEFAULT};
	}

	public static byte[] secret(String text) {
		return text.trim().getBytes(StandardCharsets.UTF_8);
	}

	public static Player read(byte[] response, byte[] secret) {
		if (response == null) throw new IllegalArgumentException("The connection did not come through the proxy");
		if (response.length <= SIGNATURE_BYTES) throw new IllegalArgumentException("The proxy sent no player data");
		byte[] signature = Arrays.copyOfRange(response, 0, SIGNATURE_BYTES);
		byte[] data = Arrays.copyOfRange(response, SIGNATURE_BYTES, response.length);
		if (!MessageDigest.isEqual(signature, sign(data, secret))) {
			throw new IllegalArgumentException("The proxy's forwarding secret does not match this server's");
		}
		ByteBuffer in = ByteBuffer.wrap(data);
		try {
			int version = readVarInt(in);
			if (version < MODERN_DEFAULT) throw new IllegalArgumentException("Unsupported forwarding version " + version);
			String address = readString(in);
			UUID uuid = new UUID(in.getLong(), in.getLong());
			String name = readString(in);
			int count = readVarInt(in);
			if (count < 0 || count > MAX_PROPERTIES) throw new IllegalArgumentException("Too many profile properties");
			List<Property> properties = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				String propertyName = readString(in);
				String value = readString(in);
				String propertySignature = in.get() != 0 ? readString(in) : null;
				properties.add(new Property(propertyName, value, propertySignature));
			}
			return new Player(address, uuid, name, properties);
		} catch (BufferUnderflowException e) {
			throw new IllegalArgumentException("The proxy sent truncated player data");
		}
	}

	static byte[] write(Player player, byte[] secret, int version) {
		ByteArrayOutputStream data = new ByteArrayOutputStream();
		writeVarInt(data, version);
		writeString(data, player.address);
		ByteBuffer uuid = ByteBuffer.allocate(16).putLong(player.uuid.getMostSignificantBits()).putLong(player.uuid.getLeastSignificantBits());
		data.write(uuid.array(), 0, 16);
		writeString(data, player.name);
		writeVarInt(data, player.properties.size());
		for (Property property : player.properties) {
			writeString(data, property.name);
			writeString(data, property.value);
			data.write(property.signature != null ? 1 : 0);
			if (property.signature != null) writeString(data, property.signature);
		}
		byte[] body = data.toByteArray();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] signature = sign(body, secret);
		out.write(signature, 0, signature.length);
		out.write(body, 0, body.length);
		return out.toByteArray();
	}

	private static byte[] sign(byte[] data, byte[] secret) {
		try {
			Mac mac = Mac.getInstance(HMAC);
			mac.init(new SecretKeySpec(secret, HMAC));
			return mac.doFinal(data);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC-SHA256 is not available", e);
		}
	}

	private static int readVarInt(ByteBuffer in) {
		int value = 0;
		for (int i = 0; i < 5; i++) {
			byte b = in.get();
			value |= (b & 0x7F) << (7 * i);
			if ((b & 0x80) == 0) return value;
		}
		throw new IllegalArgumentException("VarInt too long");
	}

	private static String readString(ByteBuffer in) {
		int length = readVarInt(in);
		if (length < 0 || length > MAX_STRING_BYTES || length > in.remaining()) throw new IllegalArgumentException("Bad string length " + length);
		byte[] bytes = new byte[length];
		in.get(bytes);
		return new String(bytes, StandardCharsets.UTF_8);
	}

	private static void writeVarInt(ByteArrayOutputStream out, int value) {
		while ((value & ~0x7F) != 0) {
			out.write((value & 0x7F) | 0x80);
			value >>>= 7;
		}
		out.write(value);
	}

	private static void writeString(ByteArrayOutputStream out, String text) {
		byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
		writeVarInt(out, bytes.length);
		out.write(bytes, 0, bytes.length);
	}
}
