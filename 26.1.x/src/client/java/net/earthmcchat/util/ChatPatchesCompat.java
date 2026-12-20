package net.earthmcchat.util;

import net.earthmcchat.EarthMCChat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

/**
 * Moves Chat Patches' search bar above the tab bar.
 *
 * <p>Both want the strip between the chat and the input box: Chat Patches puts
 * its search field and button there at a fixed offset from the bottom of the
 * screen, ending up exactly where the tabs are. Its widgets are mixed into
 * {@code ChatScreen} rather than exposed, so they are reached by reflection and
 * simply re-positioned each frame; if the fields ever disappear the mod carries
 * on untouched.
 */
public final class ChatPatchesCompat {
	private static final String MOD_ID = "chatpatches";
	/** Log tag it gives the chat it restores on join. */
	private static final String RESTORED_TAG = "Restored";
	private static final String[] WIDGET_FIELDS = {"searchField", "searchButton"};
	/** Breathing room between their search row and the top of the tab bar. */
	public static final int GAP_ABOVE_TABS = 5;
	/** Their background is drawn from the field's y, two pixels up and twelve tall. */
	private static final int BACKGROUND_TOP_INSET = 2;
	private static final int BACKGROUND_HEIGHT = 12;
	/** Their own constants, used to recognise the backdrop by its coordinates. */
	private static final int SEARCH_X = 22;
	private static final int SEARCH_Y_OFFSET = -31;

	private static boolean renderingChatScreen;
	/** The chat screen whose search bar has been moved, if any. */
	private static WeakReference<ChatScreen> movedIn = new WeakReference<>(null);

	private static Boolean present;
	private static Field @Nullable [] widgets;
	private static boolean resolved;
	private static boolean warned;
	private static boolean backdropIntercepted;

	private ChatPatchesCompat() {
	}

	public static boolean loaded() {
		if (present == null) {
			present = FabricLoader.getInstance().isModLoaded(MOD_ID);
		}
		return present;
	}

	/** Whether this is a line of an earlier session that Chat Patches has put back. */
	public static boolean isRestored(GuiMessage message) {
		return loaded() && message.tag() != null && RESTORED_TAG.equals(message.tag().logTag());
	}

	/**
	 * Bottom-aligns the search widgets against the top of the tab bar, so they
	 * stack instead of overlapping. Up there they cover the newest chat line, so
	 * they are left alone while the tabs are nowhere near them. Once moved they
	 * stay moved until chat closes, rather than hopping as unread counts change
	 * the width of the bar.
	 *
	 * @param tabBarTop y of the topmost pixel of the tab bar
	 * @param tabBarLeft x of the leftmost pixel of the tab bar
	 */
	public static void moveSearchBarAbove(ChatScreen screen, int tabBarTop, int tabBarLeft) {
		if (!loaded()) {
			return;
		}

		Field[] fields = resolve(screen);
		if (fields == null) {
			return;
		}

		if (movedIn.get() != screen) {
			if (tabBarLeft > rightEdge(screen, fields) + GAP_ABOVE_TABS) {
				return;
			}
			movedIn = new WeakReference<>(screen);
		}

		int bottom = tabBarTop - GAP_ABOVE_TABS;
		for (Field field : fields) {
			try {
				if (field.get(screen) instanceof AbstractWidget widget) {
					int wanted = bottom - widget.getHeight();
					if (widget.getY() != wanted) {
						widget.setY(wanted);
					}
				}
			} catch (ReflectiveOperationException | RuntimeException e) {
				warnOnce(e);
				widgets = null;
				resolved = true;
				return;
			}
		}
	}

	private static int rightEdge(ChatScreen screen, Field[] fields) {
		int right = 0;
		for (Field field : fields) {
			try {
				if (field.get(screen) instanceof AbstractWidget widget) {
					right = Math.max(right, widget.getX() + widget.getWidth());
				}
			} catch (ReflectiveOperationException | RuntimeException e) {
				warnOnce(e);
			}
		}
		return right;
	}

	/**
	 * Where their search field currently sits, or {@link Integer#MIN_VALUE} when
	 * it cannot be read.
	 */
	public static int searchFieldY(ChatScreen screen) {
		if (!loaded()) {
			return Integer.MIN_VALUE;
		}
		Field[] fields = resolve(screen);
		if (fields == null) {
			return Integer.MIN_VALUE;
		}
		try {
			return fields[0].get(screen) instanceof AbstractWidget widget ? widget.getY() : Integer.MIN_VALUE;
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(e);
			return Integer.MIN_VALUE;
		}
	}


	/**
	 * Brackets the part of the chat screen's frame in which their search bar is
	 * drawn, so the backdrop can be recognised without depending on the name of
	 * the method drawing it.
	 */
	public static void beginChatScreenFrame() {
		renderingChatScreen = true;
	}

	public static void endChatScreenFrame() {
		renderingChatScreen = false;
	}

	/**
	 * Whether this fill is their search bar's backdrop.
	 *
	 * <p>Matching on geometry rather than on the drawing method's name is
	 * deliberate: Mixin names merged handlers after the mixin class's position in
	 * load order, so the name changes whenever the set of installed mods changes.
	 * These coordinates come from their own constants and are drawn nowhere else.
	 */
	public static boolean isSearchBackdrop(int x1, int y1, int x2, int y2, int screenHeight) {
		return renderingChatScreen
			&& loaded()
			&& x1 == SEARCH_X - BACKGROUND_TOP_INSET
			&& y1 == screenHeight + SEARCH_Y_OFFSET - BACKGROUND_TOP_INSET
			&& y2 - y1 == BACKGROUND_HEIGHT;
	}

	/** Set by the mixin the first time it takes over their backdrop. */
	public static void noteBackdropIntercepted() {
		backdropIntercepted = true;
	}

	/** One line for {@code /emcchat} saying how far the integration actually got. */
	public static String status() {
		if (!loaded()) {
			return "Chat Patches: not installed";
		}
		if (widgets == null && resolved) {
			return "Chat Patches: installed, but its search widgets were not found";
		}
		return "Chat Patches: search bar kept clear of the tabs"
			+ (backdropIntercepted ? ", backdrop following" : ", backdrop NOT intercepted (open search once to check)");
	}

	public static int backgroundTop(int fieldY) {
		return fieldY - BACKGROUND_TOP_INSET;
	}

	public static int backgroundBottom(int fieldY) {
		return fieldY + BACKGROUND_HEIGHT - BACKGROUND_TOP_INSET;
	}

	private static Field @Nullable [] resolve(ChatScreen screen) {
		if (resolved) {
			return widgets;
		}
		resolved = true;

		Field[] found = new Field[WIDGET_FIELDS.length];
		for (int i = 0; i < WIDGET_FIELDS.length; i++) {
			Field field = findField(screen.getClass(), WIDGET_FIELDS[i]);
			if (field == null) {
				EarthMCChat.LOGGER.info(
					"Chat Patches is installed but its '{}' field was not found; leaving its search bar where it is",
					WIDGET_FIELDS[i]);
				return widgets = null;
			}
			field.setAccessible(true);
			found[i] = field;
		}
		return widgets = found;
	}

	private static @Nullable Field findField(Class<?> type, String name) {
		for (Class<?> current = type; current != null; current = current.getSuperclass()) {
			try {
				return current.getDeclaredField(name);
			} catch (NoSuchFieldException ignored) {
				// keep walking up
			}
		}
		return null;
	}

	private static void warnOnce(Exception e) {
		if (!warned) {
			warned = true;
			EarthMCChat.LOGGER.warn("Could not move Chat Patches' search bar", e);
		}
	}
}
