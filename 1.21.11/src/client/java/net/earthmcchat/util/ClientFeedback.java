package net.earthmcchat.util;

/**
 * Marks chat the mod prints itself, so it can be shown in every tab rather than
 * filed into a channel. Versions before 26.x give no other way to tell the mod's
 * own output apart from the server's.
 */
public final class ClientFeedback {
	private static boolean sending;

	private ClientFeedback() {
	}

	public static void send(Runnable print) {
		sending = true;
		try {
			print.run();
		} finally {
			sending = false;
		}
	}

	public static boolean active() {
		return sending;
	}
}
