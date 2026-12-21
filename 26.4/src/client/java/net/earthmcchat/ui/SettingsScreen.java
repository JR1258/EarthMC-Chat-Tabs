package net.earthmcchat.ui;

import net.earthmcchat.chat.ChannelIndex;
import net.earthmcchat.chat.ChannelSync;
import net.earthmcchat.chat.ChatTabs;
import net.earthmcchat.chat.CrateFilter;
import net.earthmcchat.chat.PlayerChat;
import net.earthmcchat.chat.PrefixStripper;
import net.earthmcchat.chat.WarnlistFilter;
import net.earthmcchat.config.ChatConfig;
import net.earthmcchat.config.ConfigManager;
import net.earthmcchat.config.CrateMode;
import net.earthmcchat.config.TabAlign;
import net.earthmcchat.util.ChatPatchesCompat;
import net.earthmcchat.util.Vanilla;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;

/** Settings screen, reachable from Mod Menu or {@code /emcchat settings}. */
public class SettingsScreen extends Screen {
	private static final int BUTTON_WIDTH = 170;

	private final @Nullable Screen parent;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

	public SettingsScreen(@Nullable Screen parent) {
		super(Component.translatable("emcchat.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		ChatConfig config = ConfigManager.get();

		this.layout.addTitleHeader(this.title, this.font);

		GridLayout grid = new GridLayout().spacing(4);
		GridLayout.RowHelper rows = grid.createRowHelper(2);

		rows.addChild(toggle("enabled", config.enabled, value -> config.enabled = value));
		rows.addChild(toggle("only_on_earthmc", config.onlyOnEarthMC, value -> config.onlyOnEarthMC = value));
		rows.addChild(toggle("unread_counts", config.showUnreadCounts, value -> config.showUnreadCounts = value));
		rows.addChild(toggle("auto_sync", config.autoSyncLanguageChannels, value -> config.autoSyncLanguageChannels = value));
		rows.addChild(toggle("hide_sync_output", config.hideAutoSyncOutput, value -> config.hideAutoSyncOutput = value));
		rows.addChild(toggle("show_mutes", config.showMutes, value -> config.showMutes = value));
		rows.addChild(toggle("hide_bundled", config.hideBundledTabs, value -> config.hideBundledTabs = value));
		rows.addChild(toggle("echo_commands", config.echoCommandOutput, value -> config.echoCommandOutput = value));

		TabAlign tabAlign = config.tabAlign == null ? TabAlign.RIGHT : config.tabAlign;
		rows.addChild(CycleButton.builder(TabAlign::label, tabAlign)
			.withValues(List.of(TabAlign.values()))
			.withTooltip(align -> Tooltip.create(Component.translatable("emcchat.option.tab_align.tooltip")))
			.create(0, 0, BUTTON_WIDTH, 20,
				Component.translatable("emcchat.option.tab_align"),
				(button, value) -> config.tabAlign = value));

		TabAlign hudAlign = config.hudAlign == null ? TabAlign.LEFT : config.hudAlign;
		rows.addChild(CycleButton.builder(TabAlign::label, hudAlign)
			.withValues(List.of(TabAlign.values()))
			.withTooltip(align -> Tooltip.create(Component.translatable("emcchat.option.hud_align.tooltip")))
			.create(0, 0, BUTTON_WIDTH, 20,
				Component.translatable("emcchat.option.hud_align"),
				(button, value) -> config.hudAlign = value));

		CrateMode crateMode = config.crateMessages == null ? CrateMode.ALL_TAB : config.crateMessages;
		rows.addChild(CycleButton.builder(CrateMode::label, crateMode)
			.withValues(List.of(CrateMode.values()))
			.withTooltip(mode -> Tooltip.create(Component.translatable("emcchat.option.crates.tooltip")))
			.create(0, 0, BUTTON_WIDTH, 20,
				Component.translatable("emcchat.option.crates"),
				(button, value) -> config.crateMessages = value));
		rows.addChild(number("rare_gold", config.rareGoldThreshold, List.of(32, 64, 100, 250, 500),
			value -> config.rareGoldThreshold = value));
		rows.addChild(number("stored_messages", config.maxStoredMessages, List.of(250, 500, 1000, 2500, 5000),
			value -> config.maxStoredMessages = value));
		if (ChatPatchesCompat.loaded()) {
			rows.addChild(toggle("move_search", config.moveChatPatchesSearchBar, value -> config.moveChatPatchesSearchBar = value));
		}

		this.layout.addToContents(grid);
		this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).width(200).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
	}

	private CycleButton<Boolean> toggle(String key, boolean initial, Consumer<Boolean> setter) {
		return CycleButton.onOffBuilder(initial)
			.withTooltip(value -> Tooltip.create(Component.translatable("emcchat.option." + key + ".tooltip")))
			.create(0, 0, BUTTON_WIDTH, 20,
				Component.translatable("emcchat.option." + key),
				(button, value) -> setter.accept(value));
	}

	/** Cycles through some sensible values, plus whatever was set in the config file. */
	private CycleButton<Integer> number(String key, int initial, List<Integer> choices, Consumer<Integer> setter) {
		TreeSet<Integer> values = new TreeSet<>(choices);
		values.add(initial);
		return CycleButton.<Integer>builder(value -> Component.literal(value.toString()), initial)
			.withValues(List.copyOf(values))
			.withTooltip(value -> Tooltip.create(Component.translatable("emcchat.option." + key + ".tooltip")))
			.create(0, 0, BUTTON_WIDTH, 20,
				Component.translatable("emcchat.option." + key),
				(button, value) -> setter.accept(value));
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
	}

	@Override
	public void onClose() {
		ConfigManager.save();
		ChannelIndex.rebuild();
		ChannelSync.rebuildPatterns();
		CrateFilter.rebuildPattern();
		WarnlistFilter.rebuildPattern();
		PlayerChat.rebuildPatterns();
		PrefixStripper.rebuildPatterns();
		ChatTabs.rebuildChat();

		Vanilla.setScreen(this.parent);
	}
}
