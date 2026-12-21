package com.metacontent.cobblenav.client.settings.pokefinder.filter

import com.cobblemon.mod.common.pokemon.Pokemon
import com.metacontent.cobblenav.client.gui.pokefinder.NearbySpecies
import com.metacontent.cobblenav.utils.I18nUtil.bucket
import com.metacontent.cobblenav.utils.cobblenavResource
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

/**
 * Matches species that can spawn in the selected buckets around the player.
 * shortcut: a spawned entity does not remember its bucket, so this matches by species; a species in several buckets matches all of them.
 */
class BucketFilter(buckets: MutableSet<String> = mutableSetOf()) : ValueSetFilter(buckets) {
	companion object {
		val TYPE: ResourceLocation = cobblenavResource("bucket")
	}

	override val type = TYPE

	override fun matches(pokemon: Pokemon, value: String) = value in NearbySpecies.bucketsOf(pokemon.species.resourceIdentifier)

	override fun label(value: String): Component = bucket(value)
}
