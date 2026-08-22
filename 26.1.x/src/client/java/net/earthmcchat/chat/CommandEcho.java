package net.earthmcchat.chat;

import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.util.Vanilla;
import net.minecraft.client.Minecraft;

/**
 * Shows the server's reply to a command in the tab you ran it from.
 *
 * <p>Nothing in the protocol marks a message as a reply to a command, so this is
 * a time window: for a short while after you send one, messages that matched no
 * channel are also shown in the tab that was open. The extra visibility is
 * strictly additive - a message is never taken away from the tab it belongs to,
 * so a stray line of global chat caught by the window is duplicated, never lost.
 */
public final class CommandEcho {
	private static String tabId;
	private static int expiresAtTick;

	private CommandEcho() {
	}

	public static void reset() {
		tabId = null;
		expiresAtTick = 0;
	}

	/** Called when you send a command, with the tab that was open at the time. */
	public static void noteCommandSent(String activeTabId) {
		ChatConfig config = ConfigManager.get();
		if (!config.echoCommandOutput || activeTabId == null) {
			return;
		}
		tabId = activeTabId;
		expiresAtTick = guiTicks() + Math.max(1, config.commandEchoTicks);
	}

	/** The tab a reply should also appear in, or null when the window has passed. */
	public static String pinnedTab() {
		if (tabId == null || !ConfigManager.get().echoCommandOutput) {
			return null;
		}
		if (guiTicks() > expiresAtTick) {
			tabId = null;
			return null;
		}
		return tabId;
	}

	private static int guiTicks() {
		return Vanilla.guiTicks();
	}
}
