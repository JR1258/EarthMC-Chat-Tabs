package net.earthmcchat.config;

import java.util.ArrayList;
import java.util.List;

/**
 * One EarthMC chat channel. Everything about how a channel is recognised and
 * written to lives here so it can be corrected from the config file without a
 * code change - the exact prefixes EarthMC uses are not documented anywhere, so
 * they are data, not constants.
 */
public class ChannelDef {
	/** Stable identifier, referenced by tabs. */
	public String id = "";
	/** Name shown on the tab / in command output. */
	public String name = "";
	/** Tab accent colour, {@code #RRGGBB}. */
	public String color = "#FFFFFF";
	/**
	 * The channel's own command, e.g. {@code /tc}. Used both to move into the
	 * channel and, in prefix mode, to send a single message to it. Null means
	 * the channel cannot be written to (DMs, Discord, server notices).
	 */
	public String sendCommand = null;
	/**
	 * Command that carries a single message instead of switching channel, e.g.
	 * {@code /r} for DMs. Takes precedence over {@link #sendCommand}.
	 */
	public String messagePrefix = null;
	/** Regexes matched against the message with all formatting stripped. */
	public List<String> match = new ArrayList<>();
	/**
	 * Regexes matched against the message serialised with legacy section codes
	 * (e.g. {@code §b}). Useful when two channels share a prefix but differ in
	 * colour.
	 */
	public List<String> styleMatch = new ArrayList<>();
	/** Language channels get a tab created automatically when you are in them. */
	public boolean language = false;
	/** Words that identify this channel in {@code /ch list} output. */
	public List<String> aliases = new ArrayList<>();

	public ChannelDef() {
	}

	public ChannelDef(String id, String name, String color, String sendCommand) {
		this.id = id;
		this.name = name;
		this.color = color;
		this.sendCommand = sendCommand;
	}

	public ChannelDef messagePrefix(String messagePrefix) {
		this.messagePrefix = messagePrefix;
		return this;
	}

	public ChannelDef match(String... regexes) {
		this.match.addAll(List.of(regexes));
		return this;
	}

	public ChannelDef aliases(String... words) {
		this.aliases.addAll(List.of(words));
		return this;
	}

	public ChannelDef language() {
		this.language = true;
		return this;
	}
}
