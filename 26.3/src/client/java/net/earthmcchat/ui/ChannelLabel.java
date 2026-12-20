package net.earthmcchat.ui;

import net.earthmcchat.chat.ChannelIndex;
import net.earthmcchat.chat.ChatSender;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.util.ServerCheck;
import net.earthmcchat.util.TextTools;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Prints the channel you are about to write to inside the empty chat
 * input, in the channel's own colour, matching the tab labels. It is only shown for
 * tabs carrying more than one channel: a single-channel tab says it in its name,
 * All and combined tabs do not.
 */
public final class ChannelLabel {
	private ChannelLabel() {
	}

	/** The channel to print, or null when no label belongs on screen. */
	public static ChannelDef current() {
		if (!ServerCheck.active()) {
			return null;
		}
		TabDef tab = ChatTabs.active();
		if (tab == null) {
			return null;
		}
		// Only channels you can actually write to make the label worth showing:
		// Global carries system and Discord messages too, but there is only one
		// of them you can talk in, so naming it says nothing.
		if (!tab.showsEverything() && countWritable(tab) <= 1) {
			return null;
		}

		ChannelDef def = ChatSender.activeChannel();
		return def != null ? def : ChannelIndex.byId(ChatSender.writeChannel());
	}

	private static int countWritable(TabDef tab) {
		int writable = 0;
		for (String channelId : tab.channels) {
			ChannelDef def = ChannelIndex.byId(channelId);
			if (def == null) {
				continue;
			}
			boolean canSwitch = def.sendCommand != null && !def.sendCommand.isBlank();
			boolean canPrefix = def.messagePrefix != null && !def.messagePrefix.isBlank();
			if (canSwitch || canPrefix) {
				writable++;
			}
		}
		return writable;
	}

	public static String text(ChannelDef def) {
		return def.id;
	}

	/**
	 * Draws the hint at the input box's own text origin, so it sits exactly where
	 * your first character will land.
	 */
	public static void render(GuiGraphicsExtractor graphics, Font font, int textX, int textY) {
		ChannelDef def = current();
		if (def == null) {
			return;
		}
		graphics.text(font, text(def), textX, textY, TextTools.parseColor(def.color, 0xFFFFFFFF));
	}

}
