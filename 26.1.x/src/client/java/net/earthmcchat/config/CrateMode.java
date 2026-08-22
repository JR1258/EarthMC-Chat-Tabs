package net.earthmcchat.config;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** What to do with EarthMC's "X won 18 gold from a giant gold crate" spam. */
public enum CrateMode implements StringRepresentable {
	/** Keep them, but only in the All tab, so they stay out of Global. */
	ALL_TAB("all_tab"),
	/** Drop them entirely. */
	OFF("off"),
	/** Drop the common wins; show rare ones normally. */
	RARE("rare");

	private final String name;

	CrateMode(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}

	public Component label() {
		return Component.translatable("emcchat.option.crates." + this.name);
	}
}
