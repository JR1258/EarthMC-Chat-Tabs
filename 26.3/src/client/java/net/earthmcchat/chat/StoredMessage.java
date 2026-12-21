package net.earthmcchat.chat;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

/**
 * A received message plus the channel it was classified into.
 *
 * @param pinnedTabId a tab this message should additionally appear in, on top of
 *                    the tabs carrying its channel; used for command replies
 */
public record StoredMessage(GuiMessage message, String channelId, @Nullable String pinnedTabId) {
}
