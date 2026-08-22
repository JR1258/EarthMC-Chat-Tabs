package net.earthmcchat.mixin;

import net.earthmcchat.ui.SuggestionState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Records whether the suggestion popup is actually on screen. Vanilla draws
 * either a suggestion list or a usage/error line, and neither is exposed, so
 * both draw paths are watched instead of guessing from the input text.
 */
@Mixin(CommandSuggestions.class)
public class CommandSuggestionsMixin {
	@Shadow
	@Final
	private List<FormattedCharSequence> commandUsage;

	@Inject(method = "render", at = @At("HEAD"))
	private void emcchat$resetSuggestionState(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
		SuggestionState.reset();
	}

	@Inject(method = "renderSuggestions", at = @At("RETURN"))
	private void emcchat$noteSuggestionList(
		GuiGraphics graphics, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			SuggestionState.markVisible();
		}
	}

	@Inject(method = "renderUsage", at = @At("HEAD"))
	private void emcchat$noteUsageLine(GuiGraphics graphics, CallbackInfo ci) {
		if (!this.commandUsage.isEmpty()) {
			SuggestionState.markVisible();
		}
	}
}
