package com.metacontent.cobblenav.client.gui.pokefinder

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import com.cobblemon.mod.common.pokemon.Species
import com.metacontent.cobblenav.client.gui.pokefinder.PokefinderOverlay.Companion.RADIUS
import com.metacontent.cobblenav.networking.packet.server.RequestNearbySpeciesPacket
import net.minecraft.client.Minecraft
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.AABB

object NearbySpecies {
	private var spawnable: Map<ResourceLocation, Set<String>> = emptyMap()

	/** All world spawn buckets, most common first. */
	var buckets: List<String> = emptyList()
		private set

	private var loaded: Set<ResourceLocation> = emptySet()

	var version = 0
		private set

	fun receive(species: Map<ResourceLocation, Set<String>>, buckets: List<String>) {
		spawnable = species
		this.buckets = buckets
		version++
	}

	/** Buckets [species] can spawn in around the player, as of the last refresh. */
	fun bucketsOf(species: ResourceLocation): Set<String> = spawnable[species].orEmpty()

	fun refresh() {
		RequestNearbySpeciesPacket().sendToServer()
		val player = Minecraft.getInstance().player ?: return
		loaded = player.clientLevel
			.getEntitiesOfClass(PokemonEntity::class.java, AABB.ofSize(player.position(), RADIUS, RADIUS, RADIUS))
			.mapTo(mutableSetOf()) { it.pokemon.species.resourceIdentifier }
		version++
	}

	fun species(): List<Species> = (spawnable.keys + loaded).mapNotNull(PokemonSpecies::getByIdentifier)
}
