package net.earthmcchat.chat;

import net.earthmcchat.EarthMCChat;
import net.earthmcchat.config.ChannelDef;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Compiled view of the channels in the config. Rebuilt whenever the config is (re)loaded. */
public final class ChannelIndex {
	private static final Map<String, ChannelDef> BY_ID = new LinkedHashMap<>();
	private static final List<Compiled> COMPILED = new ArrayList<>();

	private ChannelIndex() {
	}

	private record Compiled(ChannelDef def, List<Pattern> plain, List<Pattern> styled) {
	}

	public static void rebuild() {
		BY_ID.clear();
		COMPILED.clear();

		ChatConfig config = ConfigManager.get();
		for (ChannelDef def : config.channels) {
			if (def.id == null || def.id.isEmpty()) {
				continue;
			}
			BY_ID.put(def.id, def);
			COMPILED.add(new Compiled(def, compile(def.id, def.match), compile(def.id, def.styleMatch)));
		}
	}

	private static List<Pattern> compile(String channelId, List<String> regexes) {
		List<Pattern> patterns = new ArrayList<>();
		if (regexes == null) {
			return patterns;
		}
		for (String regex : regexes) {
			try {
				patterns.add(Pattern.compile(regex));
			} catch (PatternSyntaxException e) {
				EarthMCChat.LOGGER.warn("Channel '{}' has an invalid pattern '{}': {}", channelId, regex, e.getMessage());
			}
		}
		return patterns;
	}

	public static ChannelDef byId(String id) {
		return BY_ID.get(id);
	}

	public static List<ChannelDef> all() {
		return List.copyOf(BY_ID.values());
	}

	public static String displayName(String id) {
		ChannelDef def = BY_ID.get(id);
		return def == null ? id : def.name;
	}

	/**
	 * @return the id of the first channel whose patterns match, or the configured
	 *         fallback channel when nothing does
	 */
	public static String classify(String plain, String legacy) {
		for (Compiled channel : COMPILED) {
			for (Pattern pattern : channel.plain()) {
				if (pattern.matcher(plain).find()) {
					return channel.def().id;
				}
			}
			for (Pattern pattern : channel.styled()) {
				if (pattern.matcher(legacy).find()) {
					return channel.def().id;
				}
			}
		}
		return ConfigManager.get().fallbackChannel;
	}
}
