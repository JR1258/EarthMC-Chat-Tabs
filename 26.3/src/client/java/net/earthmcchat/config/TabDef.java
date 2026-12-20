package net.earthmcchat.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A tab in the chat tab bar. */
public class TabDef {
	public String id = "";
	/** Text drawn on the tab. Defaults to the channel name when created automatically. */
	public String title = "";
	/** Channel ids this tab shows. A single {@code "*"} entry means "everything". */
	public List<String> channels = new ArrayList<>();
	/**
	 * Channel typed messages are routed to while this tab is active. Null falls
	 * back to the first entry of {@link #channels}.
	 */
	public String sendChannel = null;
	/** Abbreviation used by the unread indicator on the hud, e.g. {@code WARN}. */
	public String shortTitle = null;
	public TabDef() {
	}

	public TabDef(String id, String title, String... channels) {
		this.id = id;
		this.title = title;
		this.channels = new ArrayList<>(List.of(channels));
	}

	public TabDef shortTitle(String shortTitle) {
		this.shortTitle = shortTitle;
		return this;
	}

	/** The abbreviation to print on the hud; derived from the title when unset. */
	public String shortLabel() {
		if (this.shortTitle != null && !this.shortTitle.isEmpty()) {
			return this.shortTitle;
		}
		String base = this.title == null || this.title.isEmpty() ? this.id : this.title;
		if (base.isEmpty()) {
			return "?";
		}
		return base.substring(0, Math.min(3, base.length())).toUpperCase(Locale.ROOT);
	}

	public boolean showsEverything() {
		return this.channels.size() == 1 && "*".equals(this.channels.get(0));
	}

	public boolean accepts(String channelId) {
		return this.showsEverything() || this.channels.contains(channelId);
	}

	public String sendChannelId() {
		if (this.sendChannel != null && !this.sendChannel.isEmpty()) {
			return this.sendChannel;
		}
		if (this.showsEverything() || this.channels.isEmpty()) {
			return null;
		}
		return this.channels.get(0);
	}
}
