package net.earthmcchat.ui;

import net.earthmcchat.chat.ChannelIndex;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.TabAlign;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.util.TextTools;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Draws and hit-tests the row of tabs that sits between the chat and the input box. */
public final class TabBar {
	public static final int TAB_HEIGHT = 12;
	private static final int GAP = 2;
	private static final int SIDE_MARGIN = 4;
	private static final int PADDING = 4;
	/** Distance from the bottom of the screen to the bottom of the lowest tab row. */
	private static final int BOTTOM_OFFSET = 16;

	private static final int BG_ACTIVE = 0xE0000000;
	private static final int BG_INACTIVE = 0x66000000;
	private static final int BG_HOVER = 0xA0000000;
	private static final int TEXT_INACTIVE = 0xFFA0A0A0;
	private static final int UNREAD_COLOR = 0xFFFFD24A;

	private TabBar() {
	}

	public record TabRect(int index, TabDef tab, int x, int y, int width, int height) {
		public boolean contains(double mouseX, double mouseY) {
			return mouseX >= this.x && mouseX < this.x + this.width
				&& mouseY >= this.y && mouseY < this.y + this.height;
		}
	}

	/** How far above the input box the bar sits. */
	private static int lift() {
		return Math.max(0, ConfigManager.get().tabBarLift);
	}

	/** Y of the topmost pixel of the bar's highest row, for mods sharing the strip. */
	public static int topEdge(Font font, int screenWidth, int screenHeight) {
		int top = screenHeight - BOTTOM_OFFSET - lift() - TAB_HEIGHT;
		for (TabRect rect : layout(font, screenWidth, screenHeight)) {
			top = Math.min(top, rect.y());
		}
		return top;
	}

	/** X of the leftmost pixel of the bar, for mods sharing the strip. */
	public static int leftEdge(Font font, int screenWidth, int screenHeight) {
		int left = screenWidth;
		for (TabRect rect : layout(font, screenWidth, screenHeight)) {
			left = Math.min(left, rect.x());
		}
		return left;
	}

	public static String label(TabDef tab) {
		String title = tab.title == null || tab.title.isEmpty() ? tab.id : tab.title;
		int unread = ChatTabs.unread(tab);
		if (unread > 0 && ConfigManager.get().showUnreadCounts) {
			// No brackets: they cost about ten pixels a tab and shove the rest of
			// the bar sideways every time a message lands.
			return title + " " + (unread > 99 ? "99+" : unread);
		}
		return title;
	}

	public static List<TabRect> layout(Font font, int screenWidth, int screenHeight) {
		List<TabDef> tabs = ChatTabs.tabs();
		if (tabs.isEmpty()) {
			return List.of();
		}

		int maxRowWidth = Math.max(40, screenWidth - SIDE_MARGIN * 2);
		int[] widths = new int[tabs.size()];
		int[] xs = new int[tabs.size()];
		int[] rows = new int[tabs.size()];

		int row = 0;
		int cursor = SIDE_MARGIN;
		for (int i = 0; i < tabs.size(); i++) {
			widths[i] = font.width(label(tabs.get(i))) + PADDING * 2;
			if (cursor > SIDE_MARGIN && cursor + widths[i] > SIDE_MARGIN + maxRowWidth) {
				row++;
				cursor = SIDE_MARGIN;
			}
			xs[i] = cursor;
			rows[i] = row;
			cursor += widths[i] + GAP;
		}

		int rowCount = row + 1;

		// Right alignment keeps the bar clear of the command suggestion popup and
		// of anything other mods draw above the input box.
		if (ConfigManager.get().tabAlign != TabAlign.LEFT) {
			int[] rowEnds = new int[rowCount];
			for (int i = 0; i < tabs.size(); i++) {
				rowEnds[rows[i]] = Math.max(rowEnds[rows[i]], xs[i] + widths[i]);
			}
			for (int i = 0; i < tabs.size(); i++) {
				xs[i] += screenWidth - SIDE_MARGIN - rowEnds[rows[i]];
			}
		}

		// Row 0 sits lowest, just above the input box; extra rows stack upwards over the chat.
		int lift = lift();
		List<TabRect> rects = new ArrayList<>(tabs.size());
		for (int i = 0; i < tabs.size(); i++) {
			int y = screenHeight - BOTTOM_OFFSET - lift - TAB_HEIGHT - (rowCount - 1 - rows[i]) * (TAB_HEIGHT + GAP);
			rects.add(new TabRect(i, tabs.get(i), xs[i], y, widths[i], TAB_HEIGHT));
		}
		return rects;
	}

	public static void render(GuiGraphicsExtractor graphics, Font font, int screenWidth, int screenHeight, int mouseX, int mouseY) {
		List<TabRect> rects = layout(font, screenWidth, screenHeight);
		int active = ChatTabs.activeIndex();

		for (TabRect rect : rects) {
			boolean isActive = rect.index() == active;
			boolean hovered = rect.contains(mouseX, mouseY);
			int background = isActive ? BG_ACTIVE : hovered ? BG_HOVER : BG_INACTIVE;
			graphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(), background);

			int accent = accentColor(rect.tab());
			if (isActive) {
				graphics.fill(rect.x(), rect.y() + rect.height() - 1, rect.x() + rect.width(), rect.y() + rect.height(), accent);
			}

			String label = label(rect.tab());
			int textColor = isActive ? accent : hovered ? 0xFFFFFFFF : TEXT_INACTIVE;
			if (!isActive && ChatTabs.unread(rect.tab()) > 0 && ConfigManager.get().showUnreadCounts) {
				textColor = UNREAD_COLOR;
			}
			graphics.text(font, label, rect.x() + PADDING, rect.y() + 2, textColor);
		}
	}

	public static int hit(Font font, int screenWidth, int screenHeight, double mouseX, double mouseY) {
		for (TabRect rect : layout(font, screenWidth, screenHeight)) {
			if (rect.contains(mouseX, mouseY)) {
				return rect.index();
			}
		}
		return -1;
	}

	static int accentColor(TabDef tab) {
		String channelId = tab.sendChannelId();
		if (channelId == null && !tab.channels.isEmpty()) {
			channelId = tab.channels.get(0);
		}
		ChannelDef def = channelId == null ? null : ChannelIndex.byId(channelId);
		return def == null ? 0xFFFFFFFF : TextTools.parseColor(def.color, 0xFFFFFFFF);
	}
}
