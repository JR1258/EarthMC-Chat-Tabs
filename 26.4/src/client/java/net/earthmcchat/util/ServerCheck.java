package net.earthmcchat.util;

import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.Locale;

public final class ServerCheck {
	private ServerCheck() {
	}

	/** True when the tab bar should take over chat on the server we are connected to. */
	public static boolean active() {
		ChatConfig config = ConfigManager.get();
		if (!config.enabled) {
			return false;
		}
		if (!config.onlyOnEarthMC) {
			return true;
		}
		return onEarthMC();
	}

	public static boolean onEarthMC() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.getConnection() == null) {
			return false;
		}
		ServerData server = minecraft.getCurrentServer();
		if (server == null || server.ip == null) {
			return false;
		}
		String address = server.ip.toLowerCase(Locale.ROOT);
		for (String host : ConfigManager.get().serverHosts) {
			if (host != null && !host.isEmpty() && address.contains(host.toLowerCase(Locale.ROOT))) {
				return true;
			}
		}
		return false;
	}
}
