package net.earthmcchat.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.earthmcchat.ui.SettingsScreen;

/**
 * Only loaded when Mod Menu is installed - Fabric never touches this entrypoint
 * otherwise, so Mod Menu stays an optional dependency.
 */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return SettingsScreen::new;
	}
}
