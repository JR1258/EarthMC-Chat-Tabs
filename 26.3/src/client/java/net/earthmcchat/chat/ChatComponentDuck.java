package net.earthmcchat.chat;

import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.List;

/** Implemented by the {@code ChatComponent} mixin so the tab manager can swap the visible backlog. */
public interface ChatComponentDuck {
	/**
	 * Replaces everything the chat hud is showing.
	 *
	 * @param messages the messages to show, oldest first
	 */
	void emcchat$setDisplayedMessages(List<GuiMessage> messages);

	/** Whether the chat hud holds no messages at all. */
	boolean emcchat$isEmpty();
}
