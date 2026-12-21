package dev.steamcraft.common;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
/*import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.suggestions.AskServer;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
*///?}

import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;

public final class Suggest {
	private Suggest() {
	}

	public static CompletableFuture<Suggestions> matching(Iterable<String> values, SuggestionsBuilder builder) {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String value : values) {
			if (value.toLowerCase(Locale.ROOT).startsWith(typed)) builder.suggest(value);
		}
		return builder.buildFuture();
	}

	public static CompletableFuture<Suggestions> matching(Stream<String> values, SuggestionsBuilder builder) {
		return matching((Iterable<String>) values::iterator, builder);
	}

	public static CompletableFuture<Suggestions> matching(String[] values, SuggestionsBuilder builder) {
		return matching(Arrays.asList(values), builder);
	}

	public static <S> SuggestionProvider<S> local(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> source) {
		//? if >=26.4 {
		/*return new Local(source).toBrigadier();
		*///?} else {
		return (context, builder) -> source.apply(builder);
		//?}
	}

	//? if >=26.4 {
	/*private record Local(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> source) implements ServerOnlyCustomSuggestion {
		@Override
		public CompletableFuture<Suggestions> generate(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
			return source.apply(builder);
		}

		@Override
		public CompletableFuture<Suggestions> generate(MinecraftServer server, CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
			return source.apply(builder);
		}

		@Override
		public SerializableCustomSuggestion serializable() {
			return AskServer.INSTANCE;
		}
	}
	*///?}

	public static SuggestionProvider<CommandSourceStack> onlinePlayers() {
		//? if >=26.4 {
		/*return SuggestionProviders.serverOnly((server, context, builder) -> matching(server.getPlayerList().getPlayerNamesArray(), builder));
		*///?} else {
		return (context, builder) -> matching(context.getSource().getServer().getPlayerList().getPlayerNamesArray(), builder);
		//?}
	}
}
