package net.earthmcchat.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.earthmcchat.chat.ChannelIndex;
import net.earthmcchat.chat.ChannelSync;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.chat.CrateFilter;
import net.earthmcchat.chat.PlayerChat;
import net.earthmcchat.chat.PrefixStripper;
import net.earthmcchat.chat.WarnlistFilter;
import net.earthmcchat.EarthMCChatClient;
import net.earthmcchat.ui.SettingsScreen;
import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.EarthMCChat;
import net.earthmcchat.util.ChatPatchesCompat;
import net.earthmcchat.util.ClientFeedback;
import net.earthmcchat.util.ServerCheck;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.StringJoiner;

public final class EmcChatCommand {
	private EmcChatCommand() {
	}

	/** Every tab currently on the bar, for switching. */
	private static final SuggestionProvider<FabricClientCommandSource> VISIBLE_TABS = (context, builder) -> {
		List<String> ids = new ArrayList<>();
		for (TabDef tab : ChatTabs.tabs()) {
			ids.add(tab.id);
		}
		return SharedSuggestionProvider.suggest(ids, builder);
	};

	/**
	 * Tabs that live in the config <em>and</em> are on the bar. A tab folded away
	 * behind a wider one is not something you can point at, so offering it as a
	 * removal target is just confusing; typing its id by hand still works.
	 */
	private static final SuggestionProvider<FabricClientCommandSource> REMOVABLE_TABS = (context, builder) -> {
		Set<String> onScreen = new HashSet<>();
		for (TabDef tab : ChatTabs.tabs()) {
			onScreen.add(tab.id);
		}

		List<String> ids = new ArrayList<>();
		for (TabDef tab : ConfigManager.get().tabs) {
			if (onScreen.contains(tab.id)) {
				ids.add(tab.id);
			}
		}
		return SharedSuggestionProvider.suggest(ids, builder);
	};

	/**
	 * Completes the channel being typed inside the greedy channel list, leaving
	 * the ones already named out of the suggestions.
	 */
	private static final SuggestionProvider<FabricClientCommandSource> CHANNEL_LIST = (context, builder) -> {
		String typed = builder.getRemaining();
		int lastSeparator = Math.max(typed.lastIndexOf(' '), typed.lastIndexOf(','));

		String written = lastSeparator < 0 ? "" : typed.substring(0, lastSeparator);
		List<String> alreadyNamed = new ArrayList<>(List.of(written.split("[,\\s]+")));

		SuggestionsBuilder atWord = lastSeparator < 0
			? builder
			: builder.createOffset(builder.getStart() + lastSeparator + 1);

		List<String> remaining = new ArrayList<>();
		for (ChannelDef def : ChannelIndex.all()) {
			if (!alreadyNamed.contains(def.id)) {
				remaining.add(def.id);
			}
		}
		return SharedSuggestionProvider.suggest(remaining, atWord);
	};

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext context) {
		dispatcher.register(ClientCommandManager.literal("emcchat")
			.executes(ctx -> status(ctx.getSource()))
			.then(ClientCommandManager.literal("settings").executes(ctx -> {
				EarthMCChatClient.openLater(new SettingsScreen(null));
				return 1;
			}))
			.then(ClientCommandManager.literal("reload").executes(ctx -> reload(ctx.getSource())))
			.then(ClientCommandManager.literal("config").executes(ctx -> {
				info(ctx.getSource(), "Config file: " + ConfigManager.path());
				return 1;
			}))
			.then(ClientCommandManager.literal("sync").executes(ctx -> {
				if (ChannelSync.awaitingResponse()) {
					info(ctx.getSource(), "Already waiting for a channel list.");
					return 0;
				}
				info(ctx.getSource(), "Running /ch list and reading the reply...");
				ChannelSync.requestNow(false);
				return 1;
			}))
			.then(ClientCommandManager.literal("channels").executes(ctx -> channels(ctx.getSource())))
			.then(ClientCommandManager.literal("tab")
				.then(ClientCommandManager.argument("id", StringArgumentType.word())
					.suggests(VISIBLE_TABS)
					.executes(ctx -> switchTab(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
			.then(ClientCommandManager.literal("addtab")
				.then(ClientCommandManager.argument("title", StringArgumentType.string())
					.then(ClientCommandManager.argument("channels", StringArgumentType.greedyString())
						.suggests(CHANNEL_LIST)
						.executes(ctx -> addTab(
							ctx.getSource(),
							StringArgumentType.getString(ctx, "title"),
							StringArgumentType.getString(ctx, "channels"))))))
			.then(ClientCommandManager.literal("removetab")
				.then(ClientCommandManager.argument("id", StringArgumentType.word())
					.suggests(REMOVABLE_TABS)
					.executes(ctx -> removeTab(ctx.getSource(), StringArgumentType.getString(ctx, "id"))))));
	}

	private static int status(FabricClientCommandSource source) {
		ChatConfig config = ConfigManager.get();
		info(source, "EarthMC Chat " + version() + " - " + (config.enabled ? "enabled" : "disabled")
			+ ", " + (ServerCheck.active() ? "active on this server" : "idle on this server"));

		StringJoiner tabs = new StringJoiner(", ");
		for (TabDef tab : ChatTabs.tabs()) {
			int unread = ChatTabs.unread(tab);
			tabs.add(tab.id + (unread > 0 ? "(" + unread + ")" : ""));
		}
		info(source, "Tabs: " + tabs);
		info(source, "Active: " + (ChatTabs.active() == null ? "none" : ChatTabs.active().id)
			+ ", " + ChatTabs.storedCount() + " messages stored");
		info(source, "Crate wins: " + config.crateMessages);
		if (ChatPatchesCompat.loaded()) {
			info(source, ChatPatchesCompat.status());
		}
		info(source, "Click a tab to switch, or use /emcchat tab <id>. /emcchat settings opens the options.");
		return 1;
	}

	private static int reload(FabricClientCommandSource source) {
		ConfigManager.load();
		ChannelIndex.rebuild();
		ChannelSync.rebuildPatterns();
		CrateFilter.rebuildPattern();
		WarnlistFilter.rebuildPattern();
		PlayerChat.rebuildPatterns();
		PrefixStripper.rebuildPatterns();
		ChatTabs.rebuildChat();
		info(source, "Reloaded " + ConfigManager.path().getFileName() + ".");
		return 1;
	}

	private static int channels(FabricClientCommandSource source) {
		for (ChannelDef def : ChannelIndex.all()) {
			info(source, " " + def.id + " - " + def.name
				+ (def.sendCommand == null || def.sendCommand.isBlank() ? " (plain chat)" : " (" + def.sendCommand + ")"));
		}
		return 1;
	}


	private static int switchTab(FabricClientCommandSource source, String id) {
		if (ChatTabs.setActiveById(id)) {
			info(source, "Switched to " + id + ".");
			return 1;
		}
		info(source, "No tab called '" + id + "'.");
		return 0;
	}

	/**
	 * Builds a tab from one or more channels, e.g.
	 * {@code /emcchat addtab Home nation town local}. Messages typed there go to
	 * the first channel listed until you switch by hand, after which the tab
	 * remembers where you were.
	 */
	private static int addTab(FabricClientCommandSource source, String rawTitle, String channelList) {
		// Underscores stand in for spaces, so a two-word name needs no quoting.
		String title = rawTitle.replace('_', ' ').replaceAll("\\s+", " ").trim();
		List<String> channelIds = new ArrayList<>();
		for (String raw : channelList.split("[,\\s]+")) {
			String candidate = raw.trim();
			if (candidate.isEmpty()) {
				continue;
			}
			ChannelDef def = ChannelIndex.byId(candidate);
			if (def == null) {
				info(source, "No channel called '" + candidate + "'. See /emcchat channels.");
				// Almost always a tab name with a space in it, parsed as a channel.
				info(source, "For a two-word name use an underscore: /emcchat addtab My_Tab nation town");
				return 0;
			}
			if (!channelIds.contains(def.id)) {
				channelIds.add(def.id);
			}
		}

		if (channelIds.isEmpty()) {
			info(source, "Name at least one channel, e.g. /emcchat addtab Home nation town local");
			return 0;
		}

		String id = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
		if (id.isEmpty()) {
			info(source, "'" + rawTitle + "' does not make a usable tab id.");
			return 0;
		}

		List<TabDef> tabs = ConfigManager.get().tabs;
		for (TabDef tab : tabs) {
			if (tab.id.equals(id)) {
				info(source, "There is already a tab called '" + id + "'.");
				return 0;
			}
		}

		List<String> before = new ArrayList<>();
		for (TabDef tab : ChatTabs.tabs()) {
			before.add(tab.id);
		}

		tabs.add(new TabDef(id, title, channelIds.toArray(new String[0])));
		ConfigManager.save();
		ChatTabs.rebuildChat();

		info(source, "Added the " + title + " tab (" + String.join(", ", channelIds) + ").");

		List<String> folded = new ArrayList<>(before);
		for (TabDef tab : ChatTabs.tabs()) {
			folded.remove(tab.id);
		}
		if (!folded.isEmpty()) {
			info(source, "Folded in: " + String.join(", ", folded) + ". They reappear if you remove this tab.");
		}
		return 1;
	}

	private static int removeTab(FabricClientCommandSource source, String id) {
		List<TabDef> tabs = ConfigManager.get().tabs;
		List<TabDef> remaining = new ArrayList<>();
		boolean removed = false;
		for (TabDef tab : tabs) {
			if (tab.id.equals(id)) {
				removed = true;
			} else {
				remaining.add(tab);
			}
		}
		if (!removed) {
			info(source, "No tab called '" + id + "'.");
			return 0;
		}
		ConfigManager.get().tabs = remaining;
		ConfigManager.save();
		ChatTabs.setActiveIndex(0);
		ChatTabs.rebuildChat();
		info(source, "Removed the " + id + " tab.");
		return 1;
	}

	/** Printed by the status command; a swapped jar only takes effect after a restart. */
	private static String version() {
		return FabricLoader.getInstance()
			.getModContainer(EarthMCChat.MOD_ID)
			.map(mod -> "v" + mod.getMetadata().getVersion().getFriendlyString())
			.orElse("(unknown version)");
	}

	private static void info(FabricClientCommandSource source, String message) {
		ClientFeedback.send(() -> source.sendFeedback(Component.literal(message).withStyle(ChatFormatting.GRAY)));
	}
}
