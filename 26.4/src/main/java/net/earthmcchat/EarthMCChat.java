package net.earthmcchat;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint. The mod is client-only; this exists so the mod id is
 * registered even if something loads it on the common side.
 */
public class EarthMCChat implements ModInitializer {
	public static final String MOD_ID = "emcchat";
	public static final Logger LOGGER = LoggerFactory.getLogger("EarthMC Chat");

	@Override
	public void onInitialize() {
	}
}
