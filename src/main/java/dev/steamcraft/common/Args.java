package dev.steamcraft.common;

import com.mojang.brigadier.arguments.ArgumentType;
//? if >=26.4 {
/*import net.minecraft.commands.arguments.StringArgument;
*///?} else {
import com.mojang.brigadier.arguments.StringArgumentType;
//?}

public final class Args {
	private Args() {
	}

	public static ArgumentType<String> word() {
		//? if >=26.4 {
		/*return StringArgument.word();
		*///?} else {
		return StringArgumentType.word();
		//?}
	}

	public static ArgumentType<String> greedy() {
		//? if >=26.4 {
		/*return StringArgument.greedyString();
		*///?} else {
		return StringArgumentType.greedyString();
		//?}
	}
}
