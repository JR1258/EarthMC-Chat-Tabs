package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.util.ServerCheck;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Keeps track of which channels you are in, so language channels and premium
 * chat can get their own tab, and of which one the server sends your messages to.
 *
 * <p>Two sources feed it: the reply to {@code /ch list}, which EarthMC prints as
 * {@code You are currently in trade (read), ... and local (read).}, and the live
 * {@code » You have joined the channel: german.} confirmations.
 */
public final class ChannelSync {
	private static final int RESPONSE_WINDOW_TICKS = 100;
	private static final Pattern PARTIAL_LIST = Pattern.compile(" and \\d+ other channels?");

	private static Pattern listEntryPattern;
	private static Pattern writePattern;
	private static Pattern alreadyInPattern;
	private static Pattern joinPattern;
	private static Pattern leavePattern;
	private static final List<Pattern> partyLeavePatterns = new ArrayList<>();

	private static final Set<String> joined = new LinkedHashSet<>();

	private static int ticksUntilSend = -1;
	private static int ticksUntilApply = -1;
	private static boolean hideResponse = false;

	private ChannelSync() {
	}

	/** Recompiles the parsing patterns. Call after the config is (re)loaded. */
	public static void rebuildPatterns() {
		ChatConfig config = ConfigManager.get();
		listEntryPattern = compile(config.channelListEntryPattern);
		writePattern = compile(config.channelWritePattern);
		alreadyInPattern = compile(config.channelAlreadyInPattern);
		joinPattern = compile(config.channelJoinPattern);
		leavePattern = compile(config.channelLeavePattern);

		partyLeavePatterns.clear();
		if (config.partyLeavePatterns != null) {
			for (String regex : config.partyLeavePatterns) {
				Pattern pattern = compile(regex);
				if (pattern != null) {
					partyLeavePatterns.add(pattern);
				}
			}
		}
	}

	private static Pattern compile(String regex) {
		if (regex == null || regex.isEmpty()) {
			return null;
		}
		try {
			return Pattern.compile(regex);
		} catch (PatternSyntaxException e) {
			EarthMCChat.LOGGER.warn("Invalid channel sync pattern '{}': {}", regex, e.getMessage());
			return null;
		}
	}

	public static void onJoin() {
		ChatConfig config = ConfigManager.get();
		if (config.enabled && config.autoSyncLanguageChannels && ServerCheck.onEarthMC()) {
			ticksUntilSend = Math.max(20, config.autoSyncDelayTicks);
		}
	}

	public static void onDisconnect() {
		ticksUntilSend = -1;
		ticksUntilApply = -1;
		hideResponse = false;
		joined.clear();
	}

	/** Runs the request straight away. Used by {@code /emcchat sync}. */
	public static void requestNow(boolean hideOutput) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.player.connection == null) {
			return;
		}
		hideResponse = hideOutput;
		ticksUntilApply = RESPONSE_WINDOW_TICKS;
		minecraft.player.connection.sendCommand("ch list");
	}

	public static void tick() {
		if (ticksUntilSend > 0 && --ticksUntilSend == 0) {
			ticksUntilSend = -1;
			requestNow(ConfigManager.get().hideAutoSyncOutput);
		}

		if (ticksUntilApply > 0 && --ticksUntilApply == 0) {
			ticksUntilApply = -1;
			hideResponse = false;
		}
	}

	public static boolean awaitingResponse() {
		return ticksUntilApply > 0;
	}

	public static Set<String> joinedChannels() {
		return Set.copyOf(joined);
	}

	/**
	 * Feeds a message to the parser.
	 *
	 * @return true when the message is a {@code /ch list} reply that this mod
	 *         asked for and should therefore be hidden
	 */
	public static boolean observe(String plain) {
		if (ChatTabs.partyActive()) {
			for (Pattern pattern : partyLeavePatterns) {
				if (pattern.matcher(plain).find()) {
					ChatTabs.setPartyActive(false);
					return false;
				}
			}
		}

		if (joinPattern != null) {
			Matcher matcher = joinPattern.matcher(plain);
			if (matcher.find()) {
				channelJoined(matcher.group(1));
				return false;
			}
		}

		if (leavePattern != null) {
			Matcher matcher = leavePattern.matcher(plain);
			if (matcher.find()) {
				channelLeft(matcher.group(1));
				return false;
			}
		}

		if (alreadyInPattern != null) {
			Matcher matcher = alreadyInPattern.matcher(plain);
			if (matcher.find()) {
				ChatSender.noteWriteChannel(channelIdOrName(matcher.group(1)));
				return false;
			}
		}

		// Has to start the line, or anybody could write "You are currently in ..."
		// in chat and have it believed.
		String prefix = ConfigManager.get().channelListPrefix;
		if (prefix == null || prefix.isEmpty() || !plain.startsWith(prefix)) {
			return false;
		}

		// EarthMC remembers your channel between sessions and says so on join, so
		// this is what keeps a Global tab from writing into nation chat.
		if (writePattern != null) {
			Matcher matcher = writePattern.matcher(plain);
			if (matcher.find()) {
				String id = channelIdOrName(matcher.group(1));
				ChatSender.noteWriteChannel(id);
				noteIn(id);
			}
		}

		// The join line names one channel and counts the rest, so it is no answer to
		// the question of which channels you are in.
		if (ticksUntilApply <= 0 || listEntryPattern == null || PARTIAL_LIST.matcher(plain).find()) {
			return false;
		}

		Set<String> listed = new LinkedHashSet<>();
		Matcher matcher = listEntryPattern.matcher(plain);
		while (matcher.find()) {
			String id = resolveChannelId(matcher.group(1));
			if (id != null) {
				listed.add(id);
			}
		}
		if (listed.isEmpty()) {
			return false;
		}

		joined.clear();
		joined.addAll(listed);
		ChatTabs.syncChannelTabs(joined);

		ticksUntilApply = -1;
		boolean hide = hideResponse;
		hideResponse = false;
		return hide;
	}

	/** Records that you are in a channel the server has not listed yet. */
	public static void noteIn(String id) {
		if (joined.add(id)) {
			ChatTabs.syncChannelTabs(joined);
		}
	}

	private static void channelJoined(String name) {
		String id = channelIdOrName(name);

		// The server confirms a switch this way however it was triggered, so this
		// is also how a manual /tc or /ch join is picked up.
		ChatSender.noteWriteChannel(id);

		if (ChatConfig.PARTY_CHANNEL.equals(id)) {
			ChatTabs.setPartyActive(true);
		}
		noteIn(id);
	}

	private static void channelLeft(String name) {
		String id = channelIdOrName(name);
		ChatSender.noteLeftChannel(id);

		if (ChatConfig.PARTY_CHANNEL.equals(id)) {
			ChatTabs.setPartyActive(false);
		}
		if (joined.remove(id)) {
			ChatTabs.syncChannelTabs(joined);
		}
	}

	/**
	 * The configured id for a channel, or the server's own name for one the config
	 * does not know. Writing in an unknown channel still has to count as not writing
	 * in any of the known ones.
	 */
	private static String channelIdOrName(String name) {
		String id = resolveChannelId(name);
		return id != null ? id : name.toLowerCase(Locale.ROOT);
	}

	/** Maps a channel name as the server writes it onto a configured channel id. */
	private static String resolveChannelId(String name) {
		String needle = name.toLowerCase(Locale.ROOT);
		for (ChannelDef def : ChannelIndex.all()) {
			if (def.id.equalsIgnoreCase(needle)) {
				return def.id;
			}
			for (String alias : def.aliases) {
				if (alias != null && alias.equalsIgnoreCase(needle)) {
					return def.id;
				}
			}
		}
		return null;
	}
}
