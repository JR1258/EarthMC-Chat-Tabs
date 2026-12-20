package net.earthmcchat.chat;

import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.util.ServerCheck;
import net.earthmcchat.util.Vanilla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Owns the tab list, the message backlog and which tab is on screen.
 *
 * <p>Vanilla drops any message its own filter rejects, so the mod keeps its own
 * copy of everything and rewrites the hud's backlog when you switch tabs.
 */
public final class ChatTabs {
	/** Messages produced by the client itself (mod feedback) - shown in every tab. */
	public static final String CLIENT_CHANNEL = "client";

	private static final List<StoredMessage> MESSAGES = new ArrayList<>();
	/** Tabs the mod adds by itself for this session; not written to the config file. */
	private static final List<TabDef> DYNAMIC_TABS = new ArrayList<>();
	/** Channels currently joined, as reported by the server. Premium and language ones get a tab. */
	private static final Set<String> JOINED_CHANNELS = new LinkedHashSet<>();
	/** Set once party chat is seen, since there is no way to ask whether you are in a party. */
	private static boolean partyActive = false;
	private static final Map<String, Integer> UNREAD = new HashMap<>();

	/** Tracked by id, so tabs appearing or disappearing never shifts your selection. */
	private static String activeTabId = null;

	private ChatTabs() {
	}

	/**
	 * The tabs actually on screen: the configured ones, then the session-only
	 * ones, minus any whose channels are fully carried by a wider tab.
	 */
	public static List<TabDef> tabs() {
		List<TabDef> all = new ArrayList<>(ConfigManager.get().tabs);
		all.addAll(DYNAMIC_TABS);

		if (!ConfigManager.get().hideBundledTabs) {
			return all;
		}

		List<TabDef> visible = new ArrayList<>(all.size());
		for (TabDef tab : all) {
			if (!isBundled(tab, all)) {
				visible.add(tab);
			}
		}
		return visible;
	}

	/**
	 * True when another tab carries everything this one does and more, e.g. a
	 * combined nation/town/local tab making the separate Town tab redundant. The
	 * All tab is ignored on both sides: it would otherwise swallow the whole bar.
	 */
	private static boolean isBundled(TabDef tab, List<TabDef> all) {
		if (tab.showsEverything() || tab.channels.isEmpty()) {
			return false;
		}
		for (TabDef other : all) {
			if (other.id.equals(tab.id) || other.showsEverything()) {
				continue;
			}
			if (other.channels.size() > tab.channels.size() && other.channels.containsAll(tab.channels)) {
				return true;
			}
		}
		return false;
	}

	public static TabDef active() {
		List<TabDef> tabs = tabs();
		if (tabs.isEmpty()) {
			return null;
		}
		if (activeTabId != null) {
			for (TabDef tab : tabs) {
				if (tab.id.equals(activeTabId)) {
					return tab;
				}
			}
		}
		return tabs.get(0);
	}

	public static int activeIndex() {
		TabDef active = active();
		if (active == null) {
			return 0;
		}
		List<TabDef> tabs = tabs();
		for (int i = 0; i < tabs.size(); i++) {
			if (tabs.get(i).id.equals(active.id)) {
				return i;
			}
		}
		return 0;
	}

	public static void setActiveIndex(int index) {
		List<TabDef> tabs = tabs();
		if (!tabs.isEmpty()) {
			setActive(tabs.get(Math.floorMod(index, tabs.size())));
		}
	}

	public static boolean setActiveById(String tabId) {
		for (TabDef tab : tabs()) {
			if (tab.id.equals(tabId)) {
				setActive(tab);
				return true;
			}
		}
		return false;
	}

	private static void setActive(TabDef target) {
		boolean changed = !target.id.equals(activeTabId);
		activeTabId = target.id;
		markRead(target);
		if (changed) {
			rebuildChat();
		}
	}

	/**
	 * Clears the unread counter of the tab you opened, and of every tab it makes
	 * redundant: opening All shows every channel at once, so nothing is left
	 * unread anywhere.
	 */
	private static void markRead(TabDef active) {
		UNREAD.remove(active.id);
		for (TabDef tab : tabs()) {
			if (!tab.id.equals(active.id) && covers(active, tab)) {
				UNREAD.remove(tab.id);
			}
		}
	}

	/** True when every channel {@code other} would show is already shown by {@code active}. */
	static boolean covers(TabDef active, TabDef other) {
		if (active.showsEverything()) {
			return true;
		}
		if (other.showsEverything()) {
			return false;
		}
		return active.channels.containsAll(other.channels);
	}

	public static int unread(TabDef tab) {
		return UNREAD.getOrDefault(tab.id, 0);
	}

	/**
	 * Records an incoming message.
	 *
	 * @return true when the active tab shows this channel, i.e. when the hud
	 *         should keep the message
	 */
	public static boolean record(GuiMessage message, String channelId, String pinnedTabId) {
		ChatConfig config = ConfigManager.get();

		StoredMessage stored = new StoredMessage(message, channelId, pinnedTabId);
		MESSAGES.add(stored);
		while (MESSAGES.size() > Math.max(50, config.maxStoredMessages)) {
			dropOldestOfBusiestChannel();
		}

		TabDef active = active();
		boolean visible = active == null || showsIn(active, stored);

		if (!visible) {
			for (TabDef tab : tabs()) {
				if (tab != active && showsIn(tab, stored)) {
					UNREAD.merge(tab.id, 1, Integer::sum);
				}
			}
		}

		return visible;
	}

	/**
	 * Makes room at the expense of whichever channel has the most stored. Dropping
	 * simply the oldest let a few minutes of Global push out everything said in town
	 * and nation chat that evening.
	 */
	private static void dropOldestOfBusiestChannel() {
		Map<String, Integer> counts = new HashMap<>();
		String busiest = null;
		for (StoredMessage stored : MESSAGES) {
			int count = counts.merge(stored.channelId(), 1, Integer::sum);
			if (busiest == null || count > counts.get(busiest)) {
				busiest = stored.channelId();
			}
		}
		for (int i = 0; i < MESSAGES.size(); i++) {
			if (MESSAGES.get(i).channelId().equals(busiest)) {
				MESSAGES.remove(i);
				return;
			}
		}
	}

	public static boolean accepts(TabDef tab, String channelId) {
		return CLIENT_CHANNEL.equals(channelId) || tab.accepts(channelId);
	}

	/**
	 * Whether a tab shows this message: because it carries the channel, or
	 * because the message is a reply to a command run from that tab.
	 */
	private static boolean showsIn(TabDef tab, StoredMessage stored) {
		return accepts(tab, stored.channelId()) || tab.id.equals(stored.pinnedTabId());
	}

	/** Pushes the active tab's backlog into the vanilla chat hud. */
	public static void rebuildChat() {
		ChatComponent chat = Vanilla.chat();
		// With nothing stored the hud holds messages this mod never saw, from another
		// server or from before it was switched on. Replacing them would wipe the chat.
		if (!(chat instanceof ChatComponentDuck duck) || MESSAGES.isEmpty()
			|| Minecraft.getInstance().getConnection() == null) {
			return;
		}

		// Switched off: hand every message back, then stop tracking them.
		boolean takenOver = ServerCheck.active();
		TabDef active = takenOver ? active() : null;
		List<GuiMessage> visible = new ArrayList<>();
		for (StoredMessage stored : MESSAGES) {
			if (active == null || showsIn(active, stored)) {
				visible.add(stored.message());
			}
		}
		duck.emcchat$setDisplayedMessages(visible);
		if (!takenOver) {
			clear();
		}
	}

	public static void clear() {
		MESSAGES.clear();
		UNREAD.clear();
	}

	/**
	 * Starts a new session. What was said before is kept if it is still on the hud,
	 * which is the case with mods that stop vanilla clearing chat between servers.
	 */
	public static void onJoin() {
		reset();
		if (Vanilla.chat() instanceof ChatComponentDuck duck && duck.emcchat$isEmpty()) {
			MESSAGES.clear();
		}
		rebuildChat();
	}

	public static void reset() {
		UNREAD.clear();
		DYNAMIC_TABS.clear();
		JOINED_CHANNELS.clear();
		partyActive = false;
		activeTabId = null;
	}

	/**
	 * Adds the Party tab the first time party chat arrives. There is no reliable
	 * way to ask the server whether you are in a party, but you only ever receive
	 * party messages while you are in one.
	 */
	public static void notePartyMessage() {
		if (!partyActive) {
			partyActive = true;
			rebuildDynamicTabs();
		}
	}

	public static boolean partyActive() {
		return partyActive;
	}

	/** Drops the Party tab again when you leave the party. */
	public static void setPartyActive(boolean active) {
		if (partyActive != active) {
			partyActive = active;
			rebuildDynamicTabs();
		}
	}

	public static int storedCount() {
		return MESSAGES.size();
	}

	/** Records which channels you are in and rebuilds the tabs to match. */
	public static void syncChannelTabs(Collection<String> joinedChannelIds) {
		JOINED_CHANNELS.clear();
		JOINED_CHANNELS.addAll(joinedChannelIds);
		rebuildDynamicTabs();
	}

	/**
	 * Rebuilds the session-only tabs: Premium and Party first when you are in them,
	 * then a tab for each joined language channel, in config order.
	 */
	private static void rebuildDynamicTabs() {
		TabDef before = active();
		DYNAMIC_TABS.clear();

		if (JOINED_CHANNELS.contains(ChatConfig.PREMIUM_CHANNEL) && !hasConfiguredTabFor(ChatConfig.PREMIUM_CHANNEL)) {
			ChannelDef premium = ChannelIndex.byId(ChatConfig.PREMIUM_CHANNEL);
			if (premium != null) {
				DYNAMIC_TABS.add(new TabDef(premium.id, premium.name, premium.id).shortTitle("PREM"));
			}
		}

		if (partyActive && !hasConfiguredTabFor(ChatConfig.PARTY_CHANNEL)) {
			ChannelDef party = ChannelIndex.byId(ChatConfig.PARTY_CHANNEL);
			if (party != null) {
				DYNAMIC_TABS.add(new TabDef(party.id, party.name, party.id).shortTitle("P"));
			}
		}

		for (ChannelDef def : ChannelIndex.all()) {
			if (!def.language || !JOINED_CHANNELS.contains(def.id)) {
				continue;
			}
			if (hasConfiguredTabFor(def.id)) {
				continue;
			}
			DYNAMIC_TABS.add(new TabDef(def.id, def.name, def.id));
		}

		// Rewriting the chat also scrolls it back to the bottom, so leave it alone
		// unless the tab you are reading is the one that changed.
		TabDef after = active();
		if (before == null || after == null || !before.id.equals(after.id) || !before.channels.equals(after.channels)) {
			rebuildChat();
		}
	}

	private static boolean hasConfiguredTabFor(String channelId) {
		for (TabDef tab : ConfigManager.get().tabs) {
			if (!tab.showsEverything() && tab.channels.contains(channelId)) {
				return true;
			}
		}
		return false;
	}

}
