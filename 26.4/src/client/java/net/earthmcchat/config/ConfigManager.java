package net.earthmcchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.earthmcchat.EarthMCChat;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("emcchat.json");

	private static ChatConfig config = ChatConfig.createDefault();

	private ConfigManager() {
	}

	public static ChatConfig get() {
		return config;
	}

	public static Path path() {
		return PATH;
	}

	public static void load() {
		if (!Files.exists(PATH)) {
			config = ChatConfig.createDefault();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
			ChatConfig loaded = GSON.fromJson(reader, ChatConfig.class);
			if (loaded == null) {
				throw new IOException("config file is empty");
			}
			if (loaded.channels == null || loaded.channels.isEmpty()) {
				loaded.channels = ChatConfig.defaultChannels();
			}
			if (loaded.tabs == null || loaded.tabs.isEmpty()) {
				loaded.tabs = ChatConfig.defaultTabs();
			}

			boolean outdated = loaded.configVersion < ChatConfig.CURRENT_VERSION;
			config = loaded;
			if (outdated) {
				migrate();
			}
		} catch (Exception e) {
			EarthMCChat.LOGGER.error("Failed to read {}, falling back to defaults", PATH, e);
			// The next save would overwrite it, and it may be one stray comma away from fine.
			keepCopy(".broken");
			config = ChatConfig.createDefault();
		}
	}

	/**
	 * Brings a config file written by an older build up to date without throwing
	 * away anything you set up yourself.
	 *
	 * <p>Tabs you created, and built-in tabs whose channel list you changed, are
	 * kept exactly as they are; untouched built-in tabs are refreshed so they pick
	 * up new fields, and built-in tabs added since your file was written are
	 * appended. Channels are the other way round: the shipped ones are replaced,
	 * because corrected chat patterns are the whole reason for an upgrade, while
	 * channels you added yourself are kept and take priority. The previous file is
	 * left alongside as {@code .bak} either way.
	 */
	private static void migrate() {
		keepCopy(".bak");

		ChatConfig fresh = ChatConfig.createDefault();
		int keptChannels = config.channels.size();
		int keptTabs = config.tabs.size();

		config.channels = ChatConfig.mergeChannels(config.channels, fresh.channels);
		config.tabs = ChatConfig.mergeTabs(config.tabs, fresh.tabs);
		config.channelListPrefix = fresh.channelListPrefix;
		config.channelListEntryPattern = fresh.channelListEntryPattern;
		config.channelWritePattern = fresh.channelWritePattern;
		config.channelAlreadyInPattern = fresh.channelAlreadyInPattern;
		config.channelJoinPattern = fresh.channelJoinPattern;
		config.channelLeavePattern = fresh.channelLeavePattern;
		config.cratePattern = fresh.cratePattern;
		config.mutePattern = fresh.mutePattern;
		config.playerChatPatterns = fresh.playerChatPatterns;
		config.ignoredPrefixPatterns = fresh.ignoredPrefixPatterns;
		config.configVersion = ChatConfig.CURRENT_VERSION;
		save();

		EarthMCChat.LOGGER.info("Updated {} to config version {} (kept {} of {} tabs, {} of {} channels; previous file saved as .bak)",
			PATH.getFileName(), ChatConfig.CURRENT_VERSION,
			config.tabs.size(), keptTabs, config.channels.size(), keptChannels);
	}

	private static void keepCopy(String suffix) {
		try {
			Files.copy(PATH, PATH.resolveSibling(PATH.getFileName() + suffix), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			EarthMCChat.LOGGER.warn("Could not keep a copy of {}", PATH, e);
		}
	}

	public static void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			EarthMCChat.LOGGER.error("Failed to write {}", PATH, e);
		}
	}

	public static void resetToDefaults() {
		config = ChatConfig.createDefault();
		save();
	}
}
