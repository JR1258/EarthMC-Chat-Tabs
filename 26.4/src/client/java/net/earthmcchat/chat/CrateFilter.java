package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.CrateMode;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Decides what happens to crate win announcements
 * ({@code Someone won 18 gold from a giant gold crate}).
 *
 * <p>On EarthMC these arrive in bursts during a vote party. Common wins are
 * small gold amounts; rare ones are named items or large gold amounts.
 */
public final class CrateFilter {
	/** What the router should do with a crate message. */
	public enum Result {
		/** Drop it. */
		DROP,
		/** Keep it in the crate channel, which only the All tab shows. */
		ALL_TAB_ONLY,
		/** Treat it as a normal server notice, so Global shows it too. */
		SHOW_EVERYWHERE
	}

	private static Pattern pattern;

	private CrateFilter() {
	}

	public static void rebuildPattern() {
		String regex = ConfigManager.get().cratePattern;
		if (regex == null || regex.isEmpty()) {
			pattern = null;
			return;
		}
		try {
			pattern = Pattern.compile(regex);
		} catch (PatternSyntaxException e) {
			EarthMCChat.LOGGER.warn("Invalid cratePattern '{}': {}", regex, e.getMessage());
			pattern = null;
		}
	}

	public static Result decide(String plain) {
		CrateMode mode = ConfigManager.get().crateMessages;
		if (mode == null) {
			return Result.ALL_TAB_ONLY;
		}

		return switch (mode) {
			case OFF -> Result.DROP;
			case ALL_TAB -> Result.ALL_TAB_ONLY;
			case RARE -> isRare(plain) ? Result.SHOW_EVERYWHERE : Result.DROP;
		};
	}

	/**
	 * A win counts as rare when it is a named item on the configured list, or at
	 * least {@code rareGoldThreshold} gold.
	 */
	public static boolean isRare(String plain) {
		if (pattern == null) {
			return true;
		}

		Matcher matcher = pattern.matcher(plain);
		if (!matcher.find()) {
			return true;
		}

		ChatConfig config = ConfigManager.get();

		String gold = matcher.groupCount() >= 1 ? matcher.group(1) : null;
		if (gold != null) {
			try {
				return Integer.parseInt(gold) >= config.rareGoldThreshold;
			} catch (NumberFormatException e) {
				return true;
			}
		}

		String item = matcher.groupCount() >= 2 ? matcher.group(2) : null;
		if (item == null) {
			// Nothing was won yet: "X voted and received a gold crate".
			return false;
		}
		String needle = item.trim().toLowerCase(Locale.ROOT);
		for (String rare : config.rareCrateItems) {
			if (rare != null && needle.equals(rare.toLowerCase(Locale.ROOT))) {
				return true;
			}
		}
		return false;
	}
}
