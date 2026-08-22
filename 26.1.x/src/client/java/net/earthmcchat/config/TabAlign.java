package net.earthmcchat.config;

import net.minecraft.network.chat.Component;

/** Which side of the screen the tab bar sits on. */
public enum TabAlign {
	LEFT("left"),
	RIGHT("right");

	private final String name;

	TabAlign(String name) {
		this.name = name;
	}

	public String getSerializedName() {
		return this.name;
	}

	public Component label() {
		return Component.translatable("emcchat.option.tab_align." + this.name);
	}
}
