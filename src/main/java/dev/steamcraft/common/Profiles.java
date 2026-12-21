package dev.steamcraft.common;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.steamcraft.core.proxy.VelocityForwarding;
import net.minecraft.server.MinecraftServer;
//? if >=1.21.9 {
/*import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.server.players.NameAndId;
*///?}

import java.util.List;
import java.util.UUID;

public final class Profiles {
	private Profiles() {
	}

	public static UUID id(GameProfile profile) {
		//? if >=1.21.9 {
		/*return profile.id();
		*///?} else {
		return profile.getId();
		//?}
	}

	public static String name(GameProfile profile) {
		//? if >=1.21.9 {
		/*return profile.name();
		*///?} else {
		return profile.getName();
		//?}
	}

	public static GameProfile create(UUID id, String name, List<VelocityForwarding.Property> properties) {
		//? if >=1.21.9 {
		/*Multimap<String, Property> map = LinkedHashMultimap.create();
		for (VelocityForwarding.Property property : properties) map.put(property.name, new Property(property.name, property.value, property.signature));
		return new GameProfile(id, name, new PropertyMap(map));
		*///?} else {
		GameProfile profile = new GameProfile(id, name);
		for (VelocityForwarding.Property property : properties) {
			profile.getProperties().put(property.name, new Property(property.name, property.value, property.signature));
		}
		return profile;
		//?}
	}

	public static boolean isOwner(MinecraftServer server, GameProfile profile) {
		//? if >=1.21.9 {
		/*return server.isSingleplayerOwner(new NameAndId(profile));
		*///?} else {
		return server.isSingleplayerOwner(profile);
		//?}
	}
}
