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

	// Early, because Chat Patches clears the chat itself on F3+D and cancels the rest.
	@Inject(method = "clearMessages", at = @At("HEAD"), order = 500)
	private void emcchat$clearMessages(boolean history, CallbackInfo ci) {
		// Vanilla clears the input history along with the chat when you disconnect.
		// Chat Patches stops it, so ChatTabs looks at what is left on the next join.
		if (!history) {
			ChatTabs.clear();
		}
	}

	@Override
	public boolean emcchat$isEmpty() {
		return this.allMessages.isEmpty();
	}

	@Override
	public void emcchat$setDisplayedMessages(List<GuiMessage> messages) {
		// Not cut to vanilla's 100: it trims to its own limit with the next message,
		// and Chat Patches raises that limit.
		this.allMessages.clear();
		this.allMessages.addAll(messages.reversed());
		this.refreshTrimmedMessages();
		this.resetChatScroll();
	}
}
