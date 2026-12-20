package net.earthmcchat.mixin;

import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.util.ChatPatchesCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the backdrop of Chat Patches' search bar to wherever the search bar
 * itself has been moved to.
 *
 * <p>Chat Patches draws that strip from fixed coordinates rather than from the
 * widget, so re-positioning the widget leaves the strip behind. The obvious fix
 * is to inject into the method drawing it, but Mixin names merged handlers after
 * the mixin class's index in load order - so that name changes whenever a mod is
 * added or removed. This matches the fill by its geometry instead, which is
 * derived from their own constants and stable across versions and modpacks.
 */
@Mixin(GuiGraphicsExtractor.class)
public class SearchBackdropMixin {
	private static boolean emcchat$redrawing;

	@Inject(method = "fill(IIIII)V", at = @At("HEAD"), cancellable = true)
	private void emcchat$moveSearchBackdrop(int x1, int y1, int x2, int y2, int color, CallbackInfo ci) {
		if (emcchat$redrawing || !ConfigManager.get().moveChatPatchesSearchBar) {
			return;
		}

		GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) (Object) this;
		if (!ChatPatchesCompat.isSearchBackdrop(x1, y1, x2, y2, graphics.guiHeight())) {
			return;
		}

		if (!(Minecraft.getInstance().gui.screen() instanceof ChatScreen chatScreen)) {
			return;
		}
		int fieldY = ChatPatchesCompat.searchFieldY(chatScreen);
		if (fieldY == Integer.MIN_VALUE) {
			return;
		}

		ChatPatchesCompat.noteBackdropIntercepted();

		emcchat$redrawing = true;
		try {
			graphics.fill(x1, ChatPatchesCompat.backgroundTop(fieldY), x2, ChatPatchesCompat.backgroundBottom(fieldY), color);
		} finally {
			emcchat$redrawing = false;
		}
		ci.cancel();
	}
}
