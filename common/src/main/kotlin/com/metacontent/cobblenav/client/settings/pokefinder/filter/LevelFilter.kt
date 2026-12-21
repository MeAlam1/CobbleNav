package com.metacontent.cobblenav.client.settings.pokefinder.filter

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import com.cobblemon.mod.common.pokemon.Pokemon
import com.metacontent.cobblenav.utils.I18nUtil.label
import com.metacontent.cobblenav.utils.cobblenavResource
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

/**
 * Matches Pokémon by level. Each value is one condition, a Pokémon matches if it meets any of them:
 * `50` (exactly 50), `<50` (below 50), `>50` (above 50) or `40-60` (40 to 60, inclusive).
 */
class LevelFilter(levels: MutableSet<String> = mutableSetOf()) : ValueSetFilter(levels) {
	companion object {
		val TYPE: ResourceLocation = cobblenavResource("level")

		fun range(value: String): IntRange? = when {
			value.startsWith("<") -> value.drop(1).toIntOrNull()?.let { Int.MIN_VALUE until it }

			value.startsWith(">") -> value.drop(1).toIntOrNull()?.let { (it + 1)..Int.MAX_VALUE }

			'-' in value -> {
				val from = value.substringBefore('-').toIntOrNull()
				val to = value.substringAfter('-').toIntOrNull()
				if (from != null && to != null) minOf(from, to)..maxOf(from, to) else null
			}

			else -> value.toIntOrNull()?.let { it..it }
		}
	}

	override val type = TYPE

	private fun matches(level: Int) = values().any { range(it)?.contains(level) == true }

	override fun matches(pokemon: Pokemon, value: String) = range(value)?.contains(pokemon.level) == true

	// Wild Pokémon levels reach the client through the synced nameplate level.
	override fun test(entity: PokemonEntity): Boolean = matches(entity.entityData.get(PokemonEntity.LABEL_LEVEL))

	override fun label(value: String): Component = when {
		value.startsWith("<") -> label("pokefinder.level.chip.below", value.drop(1))
		value.startsWith(">") -> label("pokefinder.level.chip.above", value.drop(1))
		'-' in value -> label("pokefinder.level.chip.between", value.substringBefore('-'), value.substringAfter('-'))
		else -> label("pokefinder.level.chip.exact", value)
	}
}
