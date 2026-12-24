package com.metacontent.cobblenav.client.settings.pokefinder.filter

import com.cobblemon.mod.common.pokemon.Pokemon
import com.metacontent.cobblenav.utils.I18nUtil.label
import com.metacontent.cobblenav.utils.cobblenavResource
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

/**
 * Matches every species introduced in the selected generations (`1` to `9`), using Cobblemon's `gen1`, `gen7b`, ... labels.
 * shortcut: only species labels are synced to the client, so regional forms count as the generation of their species.
 */
class GenerationFilter(generations: MutableSet<String> = mutableSetOf()) : ValueSetFilter(generations) {
	companion object {
		val TYPE: ResourceLocation = cobblenavResource("generation")
	}

	override val type = TYPE

	override fun matches(pokemon: Pokemon, value: String) = pokemon.species.labels.any { it.trimEnd(Char::isLetter) == "gen$value" }

	override fun label(value: String): Component = label("pokefinder.chip.generation", value)
}
