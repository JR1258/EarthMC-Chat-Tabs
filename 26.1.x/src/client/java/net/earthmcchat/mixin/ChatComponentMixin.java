package net.earthmcchat.mixin;

import net.earthmcchat.chat.ChatComponentDuck;
import net.earthmcchat.chat.ChatRouter;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.util.Vanilla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin implements ChatComponentDuck {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private List<GuiMessage> allMessages;

	@Shadow
	public abstract void resetChatScroll();

	@Shadow
	private void refreshTrimmedMessages() {
		throw new AssertionError("mixin stub");
	}

	@Shadow
	private void logChatMessage(GuiMessage message) {
		throw new AssertionError("mixin stub");
	}

	/**
	 * Vanilla drops a message entirely when it is filtered out, so every message
	 * is handed to the router first: the router keeps its own copy for the other
	 * tabs and only lets the message through when the active tab shows it.
	 */
	@Inject(
		method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
		at = @At("HEAD"),
		cancellable = true)
	private void emcchat$routeMessage(
		Component contents,
		@Nullable MessageSignature signature,
		GuiMessageSource source,
		@Nullable GuiMessageTag tag,
		CallbackInfo ci) {
		GuiMessage message = new GuiMessage(Vanilla.guiTicks(), contents, signature, source, tag);
		if (!ChatRouter.shouldDisplay(message)) {
			// Vanilla logs inside addMessage, so hidden messages would otherwise
			// go missing from latest.log entirely.
			this.logChatMessage(message);
			ci.cancel();
		}
	}

	@Inject(method = "clearMessages", at = @At("HEAD"))
	private void emcchat$clearMessages(boolean history, CallbackInfo ci) {
		ChatTabs.clear();
	}

	@Override
	public void emcchat$setDisplayedMessages(List<GuiMessage> messages) {
		int from = Math.max(0, messages.size() - 100);
		List<GuiMessage> newestFirst = new ArrayList<>(messages.size() - from);
		for (int i = messages.size() - 1; i >= from; i--) {
			newestFirst.add(messages.get(i));
		}

		this.allMessages.clear();
		this.allMessages.addAll(newestFirst);
		this.refreshTrimmedMessages();
		this.resetChatScroll();
	}
}
