package net.earthmcchat.ui;

import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.TabAlign;
import net.earthmcchat.config.TabDef;
import net.earthmcchat.util.ServerCheck;
import net.earthmcchat.util.Vanilla;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Prints unread counts in a bottom corner while chat is closed, e.g.
 * {@code G: 2  T: 1  WARN: 3}. Without it there is no way to tell that another
 * channel has something waiting until you open chat and look at the tab bar.
 */
public class UnreadHud implements HudElement {
	private static final int MARGIN = 4;
	/** Distance from the bottom of the screen to the bottom of the text. */
	private static final int BOTTOM_OFFSET = 3;
	private static final int GAP = 6;
	private static final int BACKDROP = 0x66000000;
	/** Vanilla hotbar: 182 wide, 22 tall, centred against the bottom of the screen. */
	private static final int HOTBAR_WIDTH = 182;
	private static final int HOTBAR_HEIGHT = 22;

	private record Entry(String text, int color) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		ChatConfig config = ConfigManager.get();
		if (!config.showUnreadCounts || !ServerCheck.active()) {
			return;
		}

		// While a screen is open the tab bar is already showing this.
		if (Vanilla.screen() != null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();

		List<Entry> entries = entries();
		if (entries.isEmpty()) {
			return;
		}

		Font font = minecraft.font;
		int total = 0;
		for (int i = 0; i < entries.size(); i++) {
			total += font.width(entries.get(i).text());
			if (i > 0) {
				total += GAP;
			}
		}

		int screenWidth = graphics.guiWidth();
		int screenHeight = graphics.guiHeight();
		int x = config.hudAlign == TabAlign.RIGHT
			? screenWidth - MARGIN - total
			: MARGIN;
		int y = screenHeight - BOTTOM_OFFSET - font.lineHeight;

		// On small screens or large gui scales the line would otherwise run into
		// the hotbar, so lift it above instead.
		int hotbarLeft = (screenWidth - HOTBAR_WIDTH) / 2;
		if (x + total > hotbarLeft - 2 && x < hotbarLeft + HOTBAR_WIDTH + 2) {
			y -= HOTBAR_HEIGHT;
		}

		graphics.fill(x - 2, y - 1, x + total + 2, y + font.lineHeight, BACKDROP);

		for (Entry entry : entries) {
			graphics.text(font, entry.text(), x, y, entry.color());
			x += font.width(entry.text()) + GAP;
		}
	}

	/** One entry per tab with something waiting, in tab-bar order. */
	private static List<Entry> entries() {
		List<Entry> entries = new ArrayList<>();
		TabDef active = ChatTabs.active();

		for (TabDef tab : ChatTabs.tabs()) {
			// The All tab would just repeat every other count.
			if (tab.showsEverything() || (active != null && tab.id.equals(active.id))) {
				continue;
			}
			int unread = ChatTabs.unread(tab);
			if (unread <= 0) {
				continue;
			}
			entries.add(new Entry(
				tab.shortLabel() + ": " + (unread > 99 ? "99+" : unread),
				TabBar.accentColor(tab)));
		}
		return entries;
	}
}
