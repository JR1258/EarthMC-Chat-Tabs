package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ConfigManager;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Decides whether a warnlist line is a mute, which is hidden by default. */
public final class WarnlistFilter {
	private static Pattern mutePattern;

	private WarnlistFilter() {
	}

	public static void rebuildPattern() {
		String regex = ConfigManager.get().mutePattern;
		if (regex == null || regex.isEmpty()) {
			mutePattern = null;
			return;
		}
		try {
			mutePattern = Pattern.compile(regex);
		} catch (PatternSyntaxException e) {
			EarthMCChat.LOGGER.warn("Invalid mutePattern '{}': {}", regex, e.getMessage());
			mutePattern = null;
		}
	}

	/** @return true when the message should be kept */
	public static boolean shouldShow(String plain) {
		if (ConfigManager.get().showMutes || mutePattern == null) {
			return true;
		}
		return !mutePattern.matcher(plain).find();
	}
}
