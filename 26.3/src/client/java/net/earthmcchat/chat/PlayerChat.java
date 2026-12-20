package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ConfigManager;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Recognises "somebody is talking", whichever channel they are in.
 *
 * <p>Used to keep chat out of the command-reply echo. Deciding what a command
 * reply looks like is open-ended - every plugin prints something different -
 * whereas player chat is a closed set of shapes, all ending in
 * {@code Name: message}. So the test is inverted: chat is identified, and
 * whatever is left over is treated as a possible reply.
 */
public final class PlayerChat {
	private static final List<Pattern> PATTERNS = new ArrayList<>();

	private PlayerChat() {
	}

	public static void rebuildPatterns() {
		PATTERNS.clear();
		List<String> regexes = ConfigManager.get().playerChatPatterns;
		if (regexes == null) {
			return;
		}
		for (String regex : regexes) {
			try {
				PATTERNS.add(Pattern.compile(regex));
			} catch (PatternSyntaxException e) {
				EarthMCChat.LOGGER.warn("Invalid playerChatPattern '{}': {}", regex, e.getMessage());
			}
		}
	}

	public static boolean looksLikeChat(String plain) {
		for (Pattern pattern : PATTERNS) {
			if (pattern.matcher(plain).find()) {
				return true;
			}
		}
		return false;
	}
}
