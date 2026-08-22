package net.earthmcchat.ui;

/**
 * Whether the command suggestion popup drew anything on the most recent frame.
 * The tab bar steps out of the way when it did, since both want the strip just
 * above the input box.
 */
public final class SuggestionState {
	private static boolean visible;

	private SuggestionState() {
	}

	public static void reset() {
		visible = false;
	}

	public static void markVisible() {
		visible = true;
	}

	public static boolean visible() {
		return visible;
	}
}
