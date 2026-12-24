package com.metacontent.cobblenav.config

import com.metacontent.cobblenav.ClientBridge

/** Screen corner the PokéFinder overlay sticks to. AUTO keeps it at the bottom, on the side of the hand holding the PokéFinder. */
enum class OverlayAnchor { AUTO, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

/** PokéFinder overlay shape: radar beside the info, radar above the info, or the radar alone. */
enum class OverlayLayout { HORIZONTAL, VERTICAL, COMPACT }

class ClientCobblenavConfig : Config<ClientCobblenavConfig>() {
	@Transient
	override val fileName = "client-config.json"

	var screenScale = 1f
	var enableBlurEffect = true
	var sendErrorMessagesToChat = true
	var pokefinderOverlayScale = 1f
	var pokefinderOverlayOffsetX = 10
	var pokefinderOverlayOffsetY = 10
	var pokefinderOverlayAnchor = OverlayAnchor.AUTO
	var pokefinderOverlayLayout = OverlayLayout.HORIZONTAL
	var enableDisplayOfNamesOnRadar = false
	var enablePokemonModelsOnRadar = false
	var trackArrowYOffset = 80
	var maxCloudNumber = 8
	var maxCloudVelocity = 6
	var enableItemShaking = true
	var enableMultipleModelItems = true
	var obscureUncaughtPokemon = true
	var pokenavButtonReplacesFilters = false

	// Gson writes null for missing or misspelled enum values, despite the non-null types.
	@Suppress("SENSELESS_COMPARISON")
	override fun applyToLoadedConfig(default: ClientCobblenavConfig) {
		if (pokefinderOverlayAnchor == null) pokefinderOverlayAnchor = default.pokefinderOverlayAnchor
		if (pokefinderOverlayLayout == null) pokefinderOverlayLayout = default.pokefinderOverlayLayout
	}

	override fun options(): List<ConfigOption<*>> = listOf(
		ConfigOption.FloatOption("screen_scale", { screenScale }, { screenScale = it }, 1f),
		ConfigOption.BooleanOption("enable_blur_effect", { enableBlurEffect }, { enableBlurEffect = it }, true),
		ConfigOption.BooleanOption(
			"send_error_messages_to_chat",
			{ sendErrorMessagesToChat },
			{ sendErrorMessagesToChat = it },
			true,
		),
		ConfigOption.ActionOption("pokefinder_overlay_editor") { ClientBridge.openOverlayEditor() },
		ConfigOption.FloatOption("pokefinder_overlay_scale", { pokefinderOverlayScale }, { pokefinderOverlayScale = it }, 1f),
		ConfigOption.IntOption(
			"pokefinder_overlay_offset_x",
			{ pokefinderOverlayOffsetX },
			{ pokefinderOverlayOffsetX = it },
			10,
		),
		ConfigOption.IntOption(
			"pokefinder_overlay_offset_y",
			{ pokefinderOverlayOffsetY },
			{ pokefinderOverlayOffsetY = it },
			10,
		),
		ConfigOption.EnumOption(
			"pokefinder_overlay_anchor",
			{ pokefinderOverlayAnchor },
			{ pokefinderOverlayAnchor = it },
			OverlayAnchor.entries,
			OverlayAnchor.AUTO,
		),
		ConfigOption.EnumOption(
			"pokefinder_overlay_layout",
			{ pokefinderOverlayLayout },
			{ pokefinderOverlayLayout = it },
			OverlayLayout.entries,
			OverlayLayout.HORIZONTAL,
		),
		ConfigOption.BooleanOption(
			"enable_display_of_names_on_radar",
			{ enableDisplayOfNamesOnRadar },
			{ enableDisplayOfNamesOnRadar = it },
			false,
		),
		ConfigOption.BooleanOption(
			"enable_pokemon_models_on_radar",
			{ enablePokemonModelsOnRadar },
			{ enablePokemonModelsOnRadar = it },
			false,
		),
		ConfigOption.IntOption("track_arrow_y_offset", { trackArrowYOffset }, { trackArrowYOffset = it }, 80),
		ConfigOption.IntOption("max_cloud_number", { maxCloudNumber }, { maxCloudNumber = it }, 8),
		ConfigOption.IntOption("max_cloud_velocity", { maxCloudVelocity }, { maxCloudVelocity = it }, 6),
		ConfigOption.BooleanOption("enable_item_shaking", { enableItemShaking }, { enableItemShaking = it }, true),
		ConfigOption.BooleanOption(
			"enable_multiple_model_items",
			{ enableMultipleModelItems },
			{ enableMultipleModelItems = it },
			true,
		),
		ConfigOption.BooleanOption(
			"obscure_uncaught_pokemon",
			{ obscureUncaughtPokemon },
			{ obscureUncaughtPokemon = it },
			true,
		),
		ConfigOption.BooleanOption(
			"pokenav_button_replaces_filters",
			{ pokenavButtonReplacesFilters },
			{ pokenavButtonReplacesFilters = it },
			false,
		),
	)
}
