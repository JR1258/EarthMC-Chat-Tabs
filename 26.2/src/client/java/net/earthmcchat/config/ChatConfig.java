package net.earthmcchat.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serialised config. The channel patterns below are the mod's best guess at
 * EarthMC's formats: only the global format is documented publicly
 * ({@code [Nation|Town] Player: message}), so every other prefix is written as
 * a list of alternatives and is meant to be corrected from the config file
 * corrected in the config file when the server changes them.
 */
public class ChatConfig {
	public boolean enabled = true;
	/** Only take over chat when connected to a server whose address matches {@link #serverHosts}. */
	public boolean onlyOnEarthMC = true;
	public List<String> serverHosts = new ArrayList<>(List.of("earthmc.net"));

	/** Draw an unread counter on tabs that received messages while inactive. */
	public boolean showUnreadCounts = true;
	/** Which side the tab bar sits on. Right keeps it clear of command suggestions. */
	public TabAlign tabAlign = TabAlign.RIGHT;
	/** Which bottom corner the unread indicator sits in while chat is closed. */
	public TabAlign hudAlign = TabAlign.LEFT;
	/** Pixels to raise the tab bar by, if you want it further from the input box. */
	public int tabBarLift = 0;
	/** Move Chat Patches' search bar above the tab bar instead of letting them overlap. */
	public boolean moveChatPatchesSearchBar = true;
	/**
	 * Hide a tab when a wider tab already carries all of its channels, so
	 * bundling nation, town and local into one tab drops the three single ones.
	 */
	public boolean hideBundledTabs = true;
	/** Ask the server which channels you are in on join, and build language tabs from the reply. */
	public boolean autoSyncLanguageChannels = true;
	/** Hide the {@code /ch list} reply that the auto-sync itself triggered. */
	public boolean hideAutoSyncOutput = true;
	/** Ticks to wait after joining before running the auto-sync. */
	public int autoSyncDelayTicks = 60;
	/** Messages kept per session across all tabs. */
	public int maxStoredMessages = 500;
	/** Channel used for messages that match nothing. */
	public String fallbackChannel = "global";
	/**
	 * Decoration other mods put in front of a message, removed before the channel
	 * patterns run. Chat Patches' timestamps are the usual case; without this every
	 * anchored pattern would miss and all chat would land in the fallback channel.
	 */
	public List<String> ignoredPrefixPatterns = new ArrayList<>(List.of(
		// [16:21:13] or 16:21 or [4:21:13 PM], with or without the brackets
		"^\\[?\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s?[AaPp][Mm])?\\]?\\s+",
		// a leading date, for formats that show one as well
		"^\\[?\\d{1,4}[/.-]\\d{1,2}[/.-]\\d{1,4}\\]?\\s+"));
	/** Also show a command's reply in the tab you ran the command from. */
	public boolean echoCommandOutput = true;
	/** How long after sending a command unmatched messages count as its reply. */
	public int commandEchoTicks = 20;
	/**
	 * Shapes a message takes when a player is talking, in any channel. Used the
	 * other way round from the channel patterns: anything matching these is
	 * somebody speaking, so it is never treated as a reply to your command.
	 * Recognising chat is a closed problem; recognising command output is not.
	 */
	public List<String> playerChatPatterns = new ArrayList<>(List.of(
		// badges? [Nation|Town] rank? Name: message
		"^[^\\[]{0,24}\\[[^\\]]+\\]\\s*(?:\\S{1,4}\\s)?[A-Za-z0-9_.]{1,16}: ",
		// badges, no brackets, for townless players
		"^[^\\w\\s\\[]{1,12}\\s?[A-Za-z0-9_.]{1,16}: ",
		// bare Name: message
		"^[A-Za-z0-9_]{3,16}: ",
		// "[Nation|Town] Player is holding [item]"
		"\\] .+ is holding ",
		// <Name> message, used by some chat plugins
		"<[^>]{1,40}>\\s"));

	/**
	 * Matches the optional "|Something" part of a channel prefix, as in
	 * {@code [Nation Chat|Nile]}.
	 */
	private static final String SCOPE = "(?:\\|[^\\]]*)?";

	private static final String CRATE_PATTERN =
		"(?i)^[^\\s:]+ (?:(?:won|received) (?:(\\d+) gold|an? (.+?)) from an? .*(?:crate|box)"
			+ "|(?:(?:has )?voted|got lucky) and received an? .*(?:crate|box))";

	/** Bumped when the built-in channel patterns change; see {@link ConfigManager}. */
	public static final int CURRENT_VERSION = 15;
	/**
	 * Deliberately defaults to 1, not {@link #CURRENT_VERSION}: Gson runs field
	 * initialisers, so a config file written before this key existed has to end
	 * up looking outdated rather than current.
	 */
	public int configVersion = 1;

	/** Line that introduces the reply to {@code /ch list}. */
	public String channelListPrefix = "You are currently in";
	/** Pulls each channel name out of that reply, e.g. {@code town (read)}. */
	public String channelListEntryPattern = "([A-Za-z]+) \\((?:read|write)\\)";
	/**
	 * The channel your messages currently go to, e.g. {@code nation (write)}. Read from
	 * the {@code /ch list} reply and from the shorter line EarthMC prints on join,
	 * {@code You are currently in nation (write) and 2 other channels}.
	 */
	public String channelWritePattern = "([A-Za-z]+) \\(write\\)";
	/** Printed when you ask to join the channel you are already writing in. */
	public String channelAlreadyInPattern = "^\u00bb You are already in this channel\\. Type '/channel leave ([A-Za-z]+)'";
	/** Live confirmation that you joined a channel. */
	public String channelJoinPattern = "^\u00bb You have joined the channel: ([A-Za-z]+)\\.";
	/** Live confirmation that you left a channel. */
	public String channelLeavePattern = "^\u00bb You have left the channel: ([A-Za-z]+)\\.";
	/**
	 * Lines that mean you are no longer in a party, which removes the Party tab.
	 * The wording has not been seen live, so several forms are tried.
	 */
	public List<String> partyLeavePatterns = new ArrayList<>(List.of(
		"(?i)^\u00bb? ?you (?:have )?left the party",
		"(?i)^\u00bb? ?you (?:are|were) (?:no longer in|removed from|kicked from) (?:a|the|your) party",
		"(?i)party (?:has been |was )?disbanded"));

	/** How to handle crate/vote win announcements. */
	public CrateMode crateMessages = CrateMode.ALL_TAB;
	/**
	 * Recognises a crate announcement. For a win, group 1 is the amount of gold or
	 * group 2 the name of the item. Neither is set when somebody was merely handed a
	 * crate for voting, which is never rare.
	 */
	public String cratePattern = CRATE_PATTERN;
	/** Gold wins of at least this much count as rare. */
	public int rareGoldThreshold = 100;
	/** Item wins that count as rare, matched case-insensitively. */
	public List<String> rareCrateItems = new ArrayList<>(List.of("Totem of Undying", "Trident"));

	/** Show mutes in the warnlist. Bans and warnings are always shown. */
	public boolean showMutes = false;
	/** Recognises a mute line, so it can be dropped when {@link #showMutes} is off. */
	public String mutePattern = "^[^\\s:]+ (?:tempmuted|unmuted|muted) \\S+";

	public List<ChannelDef> channels = new ArrayList<>();
	public List<TabDef> tabs = new ArrayList<>();

	public static ChatConfig createDefault() {
		ChatConfig config = new ChatConfig();
		config.configVersion = CURRENT_VERSION;
		config.channels = defaultChannels();
		config.tabs = defaultTabs();
		return config;
	}

	/** Your own channels first, so their patterns win, then the shipped ones. */
	public static List<ChannelDef> mergeChannels(List<ChannelDef> existing, List<ChannelDef> fresh) {
		Set<String> shipped = new HashSet<>();
		for (ChannelDef def : fresh) {
			shipped.add(def.id);
		}

		List<ChannelDef> merged = new ArrayList<>();
		for (ChannelDef def : existing) {
			if (def.id != null && !shipped.contains(def.id)) {
				merged.add(def);
			}
		}
		merged.addAll(fresh);
		return merged;
	}

	/** Keeps your tab order, refreshing only the built-in tabs you have not changed. */
	public static List<TabDef> mergeTabs(List<TabDef> existing, List<TabDef> fresh) {
		Map<String, TabDef> shipped = new LinkedHashMap<>();
		for (TabDef tab : fresh) {
			shipped.put(tab.id, tab);
		}

		List<TabDef> merged = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (TabDef tab : existing) {
			TabDef builtin = shipped.get(tab.id);
			boolean untouched = builtin != null && builtin.channels.equals(tab.channels);
			merged.add(untouched ? builtin : tab);
			seen.add(tab.id);
		}
		for (TabDef tab : fresh) {
			if (!seen.contains(tab.id)) {
				merged.add(tab);
			}
		}
		return merged;
	}

	public static List<ChannelDef> defaultChannels() {
		List<ChannelDef> channels = new ArrayList<>();

		// Formats below are taken from real EarthMC chat captures. Channel
		// prefixes are the full channel name in square brackets, sometimes with
		// a scope after an ASCII pipe: "[Nation Chat|Nile] Player: message".
		channels.add(new ChannelDef("dm", "DMs", "#FF7BFF", null)
			.messagePrefix("/r")
			.match("^\\[[^\\]]+ (?:\u2192|->) [^\\]]+\\]")
			.aliases("dm", "msg", "private"));

		channels.add(new ChannelDef("town", "Town", "#55FFFF", "/tc")
			.match("^\\[Town ?Chat" + SCOPE + "\\]", "^\\[TC" + SCOPE + "\\]")
			.aliases("town", "townchat", "tc"));

		channels.add(new ChannelDef("nation", "Nation", "#FFAA00", "/nc")
			.match("^\\[Nation ?Chat" + SCOPE + "\\]", "^\\[NC" + SCOPE + "\\]")
			.aliases("nation", "nationchat", "nc"));

		channels.add(new ChannelDef("local", "Local", "#5CED73", "/local")
			.match("^\\[Local" + SCOPE + "\\]")
			.aliases("local", "lc"));

		channels.add(new ChannelDef("trade", "Trade", "#FFFF55", "/tradechat")
			.match("^\\[Trade ?(?:Chat)?" + SCOPE + "\\]")
			.aliases("trade", "tradechat"));

		channels.add(new ChannelDef("premium", "Premium", "#FF55FF", "/ch join premium")
			.match("^\\[Premium" + SCOPE + "\\]")
			.aliases("premium"));

		// Bridged from Discord. The player's rank is printed before the tag,
		// e.g. "Premium [Discord] someone: hello".
		channels.add(new ChannelDef("discord", "Discord", "#7B8CFF", null)
			.match("^[^\\[]{0,32}\\[Discord\\] ")
			.aliases("discord"));

		for (Map.Entry<String, String[]> entry : LANGUAGES.entrySet()) {
			String id = entry.getKey();
			String[] data = entry.getValue();
			String display = data[0];
			String tags = data[1];
			channels.add(new ChannelDef(id, display, "#AAAAAA", "/" + id)
				.match("^\\[(?:" + tags + ")" + SCOPE + "\\]")
				.aliases(id, display.toLowerCase())
				.language());
		}

		// Party chat. Like every other channel, "/pc" switches you into it and
		// "/pc <message>" sends a single message without switching.
		channels.add(new ChannelDef("party", "Party", "#FF9E4A", "/pc")
			.match("^\\(P\\) ")
			.aliases("party", "p"));

		// Staff punishments: "Czipsu35 tempbanned shuai278762 for 1 day for '...'".
		// The name may not contain a colon: townless players chat as "Name: message",
		// and "Bob: muted him" is somebody talking, not a punishment.
		channels.add(new ChannelDef("warnlist", "Warnlist", "#FF6B6B", null)
			.match("^[^\\s:]+ (?:IP-)?(?:tempbanned|unbanned|banned|tempmuted|unmuted|muted|unwarned|warned|kicked) \\S+")
			.aliases("warnlist", "punishments"));

		// Crate and vote announcements: "X won 32 gold from a gold crate", "X won 16
		// gold from a bruh box", "X voted and received a gold crate". Matched before
		// "system" so the crate filter can act on them; only the All tab shows this
		// channel.
		channels.add(new ChannelDef("crate", "Crates", "#FFD24A", null)
			.match(CRATE_PATTERN)
			.aliases("crate", "crates"));

		// Server notices. Kept separate so they can be filtered out of Global.
		channels.add(new ChannelDef("system", "System", "#AAAAAA", null)
			.match(
				"^\u00bb ",
				"^\u2620",
				"^[^\\s:]+ (?:joined|left) the game$",
				"^\\[VoteParty\\]",
				"^\\[TownyMap\\]",
				"^You are (?:now|no longer) AFK",
				"Thanks for voting",
				"^Welcome to the server, ",
				"^\\[Towny\\] \\S+ created a new (?:town|nation)",
				"^\\[store\\.earthmc\\.net (?:\u2192|->) me\\]",
				"^>https://"));

		// "[Nation|Town] Player: message", optionally preceded by badge emoji.
		// Townless players have no bracket at all, so global is also the
		// fallback for anything that matched nothing above.
		channels.add(new ChannelDef("global", "Global", "#FFFFFF", "/global")
			.match("^[^\\[]{0,16}\\[[^\\]|]+\\|[^\\]]+\\] [^:]+: ")
			.aliases("global", "g"));

		return channels;
	}

	public static List<TabDef> defaultTabs() {
		List<TabDef> tabs = new ArrayList<>();
		tabs.add(new TabDef("all", "All", "*"));
		tabs.add(new TabDef("global", "Global", "global", "system", "discord").shortTitle("G"));
		tabs.add(new TabDef("local", "Local", "local").shortTitle("L"));
		tabs.add(new TabDef("town", "Town", "town").shortTitle("T"));
		tabs.add(new TabDef("nation", "Nation", "nation").shortTitle("N"));
		tabs.add(new TabDef("dm", "DMs", "dm").shortTitle("DM"));
		tabs.add(new TabDef("warnlist", "Warnlist", "warnlist").shortTitle("WARN"));
		return tabs;
	}

	/** id -> {display name, alternation of prefixes seen in chat}. */
	public static final Map<String, String[]> LANGUAGES = new LinkedHashMap<>();

	/** Channel the crate filter promotes rare wins into, so they show in Global too. */
	public static final String CRATE_CHANNEL = "crate";

	/** Channel whose first message makes a Party tab appear. */
	public static final String PARTY_CHANNEL = "party";

	/** Premium members' chat. Gets a tab while you are in it. */
	public static final String PREMIUM_CHANNEL = "premium";

	/** Channel holding staff bans, warnings and mutes. */
	public static final String WARNLIST_CHANNEL = "warnlist";

	static {
		LANGUAGES.put("chinese", new String[]{"Chinese", "CN|ZH|CHI|Chinese|中文"});
		LANGUAGES.put("czech", new String[]{"Czech", "CZ|CZE|Czech|Čeština"});
		LANGUAGES.put("dutch", new String[]{"Dutch", "NL|DUT|Dutch|Nederlands"});
		LANGUAGES.put("french", new String[]{"French", "FR|FRE|French|Français"});
		LANGUAGES.put("german", new String[]{"German", "DE|GER|German|Deutsch"});
		LANGUAGES.put("italian", new String[]{"Italian", "IT|ITA|Italian|Italiano"});
		LANGUAGES.put("japanese", new String[]{"Japanese", "JP|JA|JPN|Japanese|日本語"});
		LANGUAGES.put("polish", new String[]{"Polish", "PL|POL|Polish|Polski"});
		LANGUAGES.put("portuguese", new String[]{"Portuguese", "PT|POR|Portuguese|Português"});
		LANGUAGES.put("russian", new String[]{"Russian", "RU|RUS|Russian|Русский"});
		LANGUAGES.put("spanish", new String[]{"Spanish", "ES|SPA|Spanish|Español|Espanol"});
		LANGUAGES.put("swedish", new String[]{"Swedish", "SE|SV|SWE|Swedish|Svenska"});
		LANGUAGES.put("turkish", new String[]{"Turkish", "TR|TUR|Turkish|Türkçe"});
		LANGUAGES.put("ukrainian", new String[]{"Ukrainian", "UA|UK|UKR|Ukrainian|Українська"});
	}
}
