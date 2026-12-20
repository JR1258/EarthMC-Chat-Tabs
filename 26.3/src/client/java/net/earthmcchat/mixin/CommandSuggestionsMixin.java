package net.earthmcchat.mixin;

import net.earthmcchat.ui.SuggestionState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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

	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void emcchat$resetSuggestionState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
		SuggestionState.reset();
	}

	@Inject(method = "extractSuggestions", at = @At("RETURN"))
	private void emcchat$noteSuggestionList(
		GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			SuggestionState.markVisible();
		}
	}

	@Inject(method = "extractUsage", at = @At("HEAD"))
	private void emcchat$noteUsageLine(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (!this.commandUsage.isEmpty()) {
			SuggestionState.markVisible();
		}
	}
}
