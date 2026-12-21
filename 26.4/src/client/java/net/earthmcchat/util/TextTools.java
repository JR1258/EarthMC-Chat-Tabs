package net.earthmcchat.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Map;
import java.util.Optional;

/** Turns chat components into the two forms the channel matcher works with. */
public final class TextTools {
	private static final Map<String, Character> NAMED_COLORS = Map.ofEntries(
		Map.entry("black", '0'),
		Map.entry("dark_blue", '1'),
		Map.entry("dark_green", '2'),
		Map.entry("dark_aqua", '3'),
		Map.entry("dark_red", '4'),
		Map.entry("dark_purple", '5'),
		Map.entry("gold", '6'),
		Map.entry("gray", '7'),
		Map.entry("dark_gray", '8'),
		Map.entry("blue", '9'),
		Map.entry("green", 'a'),
		Map.entry("aqua", 'b'),
		Map.entry("red", 'c'),
		Map.entry("light_purple", 'd'),
		Map.entry("yellow", 'e'),
		Map.entry("white", 'f'));

	/** What vanilla draws an icon in place of, such as a player's face. */
	private static final String ICON = "\uFFFC";

	private TextTools() {
	}

	/**
	 * The message with every bit of styling removed - what {@code match} patterns run
	 * against. Icons are left out: Chat Heads puts one before each name, which
	 * {@code getString()} writes as {@code [Steve head]Steve} and no pattern expects.
	 */
	public static String plain(Component component) {
		StringBuilder out = new StringBuilder();
		component.visitWithoutResult((style, text) -> {
			if (!ICON.equals(text)) {
				out.append(text);
			}
			return Optional.empty();
		}, Style.EMPTY);
		return out.toString();
	}

	/**
	 * The message re-serialised with legacy section codes - what {@code styleMatch}
	 * patterns run against. Custom (non-vanilla) colours are written as
	 * {@code §#rrggbb}, which is not a real Minecraft code but is easy to match on.
	 */
	public static String legacy(Component component) {
		StringBuilder out = new StringBuilder();
		component.visitWithoutResult((style, text) -> {
			if (ICON.equals(text)) {
				return Optional.empty();
			}
			appendStyle(out, style);
			out.append(text);
			return Optional.empty();
		}, Style.EMPTY);
		return out.toString();
	}

	private static void appendStyle(StringBuilder out, Style style) {
		out.append('§').append('r');

		TextColor color = style.getColor();
		if (color != null) {
			String serialized = color.serialize();
			Character code = NAMED_COLORS.get(serialized);
			if (code != null) {
				out.append('§').append(code);
			} else {
				out.append('§').append(serialized);
			}
		}

		if (style.isObfuscated()) {
			out.append("§k");
		}
		if (style.isBold()) {
			out.append("§l");
		}
		if (style.isStrikethrough()) {
			out.append("§m");
		}
		if (style.isUnderlined()) {
			out.append("§n");
		}
		if (style.isItalic()) {
			out.append("§o");
		}
	}

	/** Parses {@code #RRGGBB} into an opaque ARGB int, falling back to white. */
	public static int parseColor(String hex, int fallback) {
		if (hex == null) {
			return fallback;
		}
		String value = hex.startsWith("#") ? hex.substring(1) : hex;
		try {
			return 0xFF000000 | (int) (Long.parseLong(value, 16) & 0xFFFFFF);
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
