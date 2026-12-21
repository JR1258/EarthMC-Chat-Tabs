package net.earthmcchat;

import net.earthmcchat.chat.ChannelIndex;
import net.earthmcchat.chat.ChannelSync;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.chat.ChatSender;
import net.earthmcchat.chat.CrateFilter;
import net.earthmcchat.chat.PlayerChat;
import net.earthmcchat.chat.PrefixStripper;
import net.earthmcchat.chat.WarnlistFilter;
import net.earthmcchat.command.EmcChatCommand;
import net.earthmcchat.config.ConfigManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.earthmcchat.ui.UnreadHud;
import net.earthmcchat.util.Vanilla;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

public class EarthMCChatClient implements ClientModInitializer {
	private static @Nullable Screen queuedScreen;

	/**
	 * Opens a screen on the next tick. Opening one straight from a command does
	 * not work: the chat screen closes itself afterwards and would take the new
	 * screen with it.
	 */
	public static void openLater(Screen screen) {
		queuedScreen = screen;
	}

	private static void openQueuedScreen(Minecraft client) {
		if (queuedScreen != null) {
			Screen screen = queuedScreen;
			queuedScreen = null;
			Vanilla.setScreen(screen);
		}
	}

	@Override
	public void onInitializeClient() {
		ConfigManager.load();
		ChannelIndex.rebuild();
		ChannelSync.rebuildPatterns();
		CrateFilter.rebuildPattern();
		WarnlistFilter.rebuildPattern();
		PlayerChat.rebuildPatterns();
		PrefixStripper.rebuildPatterns();

		ClientCommandRegistrationCallback.EVENT.register(EmcChatCommand::register);
		HudElementRegistry.addLast(
			Identifier.fromNamespaceAndPath(EarthMCChat.MOD_ID, "unread_indicator"),
			new UnreadHud());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ChannelSync.tick();
			openQueuedScreen(client);
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ChatTabs.onJoin();
			ChatSender.reset();
			ChannelSync.onJoin();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ChatTabs.reset();
			ChatSender.reset();
			ChannelSync.onDisconnect();
		});

		EarthMCChat.LOGGER.info("EarthMC Chat ready ({} channels, {} tabs)",
			ChannelIndex.all().size(), ChatTabs.tabs().size());
	}
}
