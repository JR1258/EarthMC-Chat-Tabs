package net.earthmcchat.chat;

import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.util.ClientFeedback;
import net.earthmcchat.util.ServerCheck;
import net.earthmcchat.util.Vanilla;
import net.earthmcchat.util.TextTools;
import net.minecraft.client.GuiMessage;

/** Entry point used by the chat hud mixin for every incoming message. */
public final class ChatRouter {
	private ChatRouter() {
	}

	/**
	 * @return true when the vanilla chat hud should keep and display the message
	 */
	public static boolean shouldDisplay(GuiMessage message) {
		if (!ServerCheck.active()) {
			return true;
		}

		// Stripped only for matching; the message is stored and shown untouched.
		String plain = PrefixStripper.strip(TextTools.plain(message.content()));
		String legacy = TextTools.legacy(message.content());

		String channelId = Vanilla.isClientMessage(message) || ClientFeedback.active()
			? ChatTabs.CLIENT_CHANNEL
			: ChannelIndex.classify(plain, legacy);

		if (ChannelSync.observe(plain)) {
			return false;
		}

		if (ChatConfig.PARTY_CHANNEL.equals(channelId)) {
			ChatTabs.notePartyMessage();
		}

		if (ChatConfig.WARNLIST_CHANNEL.equals(channelId) && !WarnlistFilter.shouldShow(plain)) {
			return false;
		}

		if (ChatConfig.CRATE_CHANNEL.equals(channelId)) {
			switch (CrateFilter.decide(plain)) {
				case DROP -> {
					return false;
				}
				case SHOW_EVERYWHERE -> channelId = "system";
				case ALL_TAB_ONLY -> {
				}
			}
		}

		// A command's reply matches no channel, so it lands on the fallback. Anything
		// that reads as somebody talking is excluded, which is what keeps ordinary
		// chat from being pulled into the tab you ran the command from.
		String pinnedTab = ConfigManager.get().fallbackChannel.equals(channelId) && !PlayerChat.looksLikeChat(plain)
			? CommandEcho.pinnedTab()
			: null;

		return ChatTabs.record(message, channelId, pinnedTab);
	}
}
