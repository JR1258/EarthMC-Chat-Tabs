package net.earthmcchat.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/**
 * The handful of vanilla entry points that moved between Minecraft versions.
 *
 * <p>Everything else in the mod compiles unchanged across versions; keeping the
 * differences here means a port only has to rewrite this one file. This is the
 * 26.3 version, unchanged since 26.2, where the hud and the screen stack were split
 * out of {@code Gui}.
 */
public final class Vanilla {
	private Vanilla() {
	}

	public static @Nullable ChatComponent chat() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.gui == null ? null : minecraft.gui.hud.getChat();
	}

	public static int guiTicks() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.gui == null ? 0 : minecraft.gui.hud.getGuiTicks();
	}

	public static @Nullable Screen screen() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.gui == null ? null : minecraft.gui.screen();
	}

	public static void setScreen(@Nullable Screen screen) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gui != null) {
			minecraft.gui.setScreen(screen);
		}
	}
}
