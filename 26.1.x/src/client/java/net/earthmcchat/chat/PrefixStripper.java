package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ConfigManager;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Removes decoration another mod has put in front of a message before the
 * channel patterns look at it.
 *
 * <p>Chat Patches' timestamps are the reason this exists: it prepends something
 * like {@code [16:21:13] } while the message is still on its way to the chat hud,
 * so by the time this mod sees it every {@code ^}-anchored pattern misses and
 * everything falls into the fallback channel. Only matching is affected - what
 * you see on screen is still the message exactly as it arrived.
 */
public final class PrefixStripper {
	/** Guards against a pathological pattern looping forever. */
	private static final int MAX_ROUNDS = 4;

	private static final List<Pattern> PATTERNS = new ArrayList<>();

	private PrefixStripper() {
	}

	public static void rebuildPatterns() {
		PATTERNS.clear();
		List<String> regexes = ConfigManager.get().ignoredPrefixPatterns;
		if (regexes == null) {
			return;
		}
		for (String regex : regexes) {
			try {
				PATTERNS.add(Pattern.compile(regex));
			} catch (PatternSyntaxException e) {
				EarthMCChat.LOGGER.warn("Invalid ignoredPrefixPattern '{}': {}", regex, e.getMessage());
			}
		}
	}

	/** The message as the patterns should see it, with any leading decoration removed. */
	public static String strip(String plain) {
		if (PATTERNS.isEmpty()) {
			return plain;
		}

		String result = plain;
		// A date and a time can be separate prefixes, so keep going until nothing bites.
		for (int round = 0; round < MAX_ROUNDS; round++) {
			boolean stripped = false;
			for (Pattern pattern : PATTERNS) {
				Matcher matcher = pattern.matcher(result);
				if (matcher.find() && matcher.start() == 0 && matcher.end() > 0) {
					result = result.substring(matcher.end());
					stripped = true;
				}
			}
			if (!stripped) {
				break;
			}
		}
		return result;
	}
}
