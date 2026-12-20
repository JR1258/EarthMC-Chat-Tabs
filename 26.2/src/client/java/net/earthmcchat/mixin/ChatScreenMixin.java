package net.earthmcchat.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.earthmcchat.chat.ChatSender;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.ui.ChannelLabel;
import net.earthmcchat.ui.SuggestionState;
import net.earthmcchat.ui.TabBar;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.util.ChatPatchesCompat;
import net.earthmcchat.util.ServerCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
	@Shadow
	protected EditBox input;

	@Inject(
		method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
		at = @At("TAIL"))
	private void emcchat$renderTabBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (!ServerCheck.active()) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();

		if (emcchat$tabsVisible()) {
			TabBar.render(graphics, minecraft.font, graphics.guiWidth(), graphics.guiHeight(), mouseX, mouseY);
		}

		ChatPatchesCompat.endChatScreenFrame();
	}

	/**
	 * The channel hint goes in after the chat but before the widgets, so it sits
	 * on top of the input box's backdrop while the blinking cursor still draws
	 * over it rather than the other way round.
	 */
	@Inject(
		method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/ChatComponent;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
			shift = At.Shift.AFTER))
	private void emcchat$renderChannelHint(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (!ServerCheck.active()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		// Done before the widgets are laid out, so the moved search bar is drawn
		// and clicked in its new place.
		// Not tied to whether the bar is currently on screen: the search bar should
		// keep one position rather than hopping about as suggestions come and go.
		if (ConfigManager.get().moveChatPatchesSearchBar) {
			ChatPatchesCompat.beginChatScreenFrame();
			ChatPatchesCompat.moveSearchBarAbove(
				(ChatScreen) (Object) this,
				TabBar.topEdge(minecraft.font, graphics.guiWidth(), graphics.guiHeight()),
				TabBar.leftEdge(minecraft.font, graphics.guiWidth(), graphics.guiHeight()));
		}

		if (this.input != null && this.input.getValue().isEmpty()) {
			ChannelLabel.render(graphics, minecraft.font, this.input.getX(), this.input.getY());
		}
	}

	/**
	 * The bar steps aside only while the suggestion popup is actually up; typing
	 * an ordinary message leaves the tabs clickable.
	 */
	private boolean emcchat$tabsVisible() {
		return !SuggestionState.visible();
	}

	@Inject(
		method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z",
		at = @At("HEAD"),
		cancellable = true)
	private void emcchat$clickTabBar(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (!ServerCheck.active() || event.button() != InputConstants.MOUSE_BUTTON_LEFT || !emcchat$tabsVisible()) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		int index = TabBar.hit(
			minecraft.font,
			minecraft.getWindow().getGuiScaledWidth(),
			minecraft.getWindow().getGuiScaledHeight(),
			event.x(),
			event.y());
		if (index >= 0) {
			ChatTabs.setActiveIndex(index);
			cir.setReturnValue(true);
		}
	}

	@ModifyVariable(method = "handleChatInput(Ljava/lang/String;Z)V", at = @At("HEAD"), argsOnly = true, index = 1)
	private String emcchat$routeOutgoing(String message) {
		return ChatSender.route(message);
	}

	/**
	 * Fires as soon as the input box changes, which is where the channel switch
	 * belongs: by the time you press enter the server has already moved you.
	 */
	@Inject(method = "onEdited(Ljava/lang/String;)V", at = @At("HEAD"))
	private void emcchat$prepareChannel(String value, CallbackInfo ci) {
		if (!value.isEmpty() && !value.startsWith("/")) {
			ChatSender.prepareForTyping();
		}
	}
}
