package net.earthmcchat.chat;

import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.util.ClientFeedback;
import net.earthmcchat.util.ServerCheck;
import net.earthmcchat.util.Vanilla;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Makes what you type go to the channel of the tab you are looking at, by moving
 * you into that channel the way you would by hand: {@code /tc}, then the message.
 *
 * <p>A tab that carries several channels remembers which of them you last used,
 * so leaving a combined nation/town/local tab for Global and coming back puts you
 * back in the channel you were actually talking in.
 */
public final class ChatSender {
	/**
	 * Used until the server says where you are. Matches no channel, so the first
	 * message from a tab always switches rather than trusting a guess.
	 */
	private static final String UNKNOWN_CHANNEL = "";

	private static String writeChannel = UNKNOWN_CHANNEL;
	/** tab id -> the channel you last wrote to while that tab was open. */
	private static final Map<String, String> lastChannelPerTab = new HashMap<>();
	private static final Set<String> warnedChannels = new HashSet<>();

	private ChatSender() {
	}

	public static void reset() {
		CommandEcho.reset();
		writeChannel = UNKNOWN_CHANNEL;
		lastChannelPerTab.clear();
		warnedChannels.clear();
	}

	/** The channel we believe your plain messages currently go to. */
	public static String writeChannel() {
		return writeChannel;
	}

	/**
	 * Moves into the active tab's channel if we are not already there. Called as
	 * soon as you start typing, so the switch and its confirmation happen before
	 * the message is sent rather than racing it.
	 */
	public static void prepareForTyping() {
		if (!ServerCheck.active()) {
			return;
		}
		ChannelDef def = activeChannel();
		if (def != null && def.messagePrefix == null && def.sendCommand != null && !def.sendCommand.isBlank()) {
			switchTo(def);
		}
	}

	/**
	 * @return the message to actually send, after any rewriting
	 */
	public static String route(String message) {
		if (message == null || message.isEmpty() || !ServerCheck.active()) {
			return message;
		}

		if (message.startsWith("/")) {
			noteManualChannelCommand(message);
			TabDef tab = ChatTabs.active();
			CommandEcho.noteCommandSent(tab == null ? null : tab.id);
			return message;
		}

		ChannelDef def = activeChannel();
		if (def == null) {
			return message;
		}

		// DMs cannot be switched into; they are answered with /r instead.
		if (def.messagePrefix != null && !def.messagePrefix.isBlank()) {
			return def.messagePrefix.trim() + " " + message;
		}

		if (def.sendCommand == null || def.sendCommand.isBlank()) {
			warnUnwritable(def);
			return message;
		}

		// prepareForTyping usually moved us already; repeat the check in case the
		// message never went through the input box (macros, pasting).
		switchTo(def);
		return message;
	}

	/** The channel the active tab writes to, honouring what you last used there. */
	public static ChannelDef activeChannel() {
		TabDef tab = ChatTabs.active();
		if (tab == null) {
			return null;
		}

		String remembered = lastChannelPerTab.get(tab.id);
		if (remembered != null && ChatTabs.accepts(tab, remembered)) {
			ChannelDef def = ChannelIndex.byId(remembered);
			if (def != null) {
				return def;
			}
		}

		String channelId = tab.sendChannelId();
		return channelId == null ? null : ChannelIndex.byId(channelId);
	}

	private static void switchTo(ChannelDef def) {
		if (def.id.equals(writeChannel)) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.player.connection == null) {
			return;
		}

		String command = def.sendCommand.trim();
		minecraft.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
		noteWriteChannel(def.id);
	}

	/** Keeps our idea of the write channel honest when you type the command yourself. */
	private static void noteManualChannelCommand(String message) {
		String typed = message.trim().toLowerCase(Locale.ROOT);
		for (ChannelDef def : ChannelIndex.all()) {
			if (def.sendCommand == null || def.sendCommand.isBlank()) {
				continue;
			}
			if (typed.equals(def.sendCommand.trim().toLowerCase(Locale.ROOT))) {
				noteWriteChannel(def.id);
				return;
			}
		}
	}

	/**
	 * Called both for our own switches and for the server's "you have joined the
	 * channel" confirmations, so switching by any means is picked up.
	 */
	public static void noteWriteChannel(String channelId) {
		writeChannel = channelId;

		TabDef tab = ChatTabs.active();
		if (tab != null && !tab.showsEverything() && ChatTabs.accepts(tab, channelId)) {
			lastChannelPerTab.put(tab.id, channelId);
		}
	}

	/**
	 * Called when you leave a channel. The server moves you to another one without
	 * saying which, so leaving the one you were writing in makes it unknown.
	 */
	public static void noteLeftChannel(String channelId) {
		if (channelId.equals(writeChannel)) {
			writeChannel = UNKNOWN_CHANNEL;
		}
		lastChannelPerTab.values().removeIf(channelId::equals);
	}

	/**
	 * Warns once per channel that a tab cannot route, so a message meant for that
	 * channel is not quietly sent to whatever channel you were last in.
	 */
	private static void warnUnwritable(ChannelDef def) {
		if (!warnedChannels.add(def.id)) {
			return;
		}
		ChatComponent chat = Vanilla.chat();
		if (chat == null) {
			return;
		}
		ClientFeedback.send(() -> chat.addMessage(
			Component.translatable("emcchat.warn.no_send_command", def.name, def.id)
				.withStyle(ChatFormatting.YELLOW)));
	}
}
