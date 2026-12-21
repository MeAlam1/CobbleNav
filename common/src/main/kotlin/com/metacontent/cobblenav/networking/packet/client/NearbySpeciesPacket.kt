package com.metacontent.cobblenav.networking.packet.client

import com.cobblemon.mod.common.util.readString
import com.cobblemon.mod.common.util.writeString
import com.metacontent.cobblenav.networking.packet.CobblenavNetworkPacket
import com.metacontent.cobblenav.utils.cobblenavResource
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.resources.ResourceLocation

/** [species] maps every species that can spawn nearby to its spawn buckets; [buckets] lists all world buckets, most common first. */
class NearbySpeciesPacket(val species: Map<ResourceLocation, Set<String>>, val buckets: List<String>) : CobblenavNetworkPacket<NearbySpeciesPacket> {
	companion object {
		val ID = cobblenavResource("nearby_species")
		fun decode(buffer: RegistryFriendlyByteBuf) = NearbySpeciesPacket(
			buffer.readMap({ it.readResourceLocation() }, { buf -> buf.readList { it.readString() }.toSet() }),
			buffer.readList { it.readString() },
		)
	}

	override val id = ID

	override fun encode(buffer: RegistryFriendlyByteBuf) {
		buffer.writeMap(species, { buf, id -> buf.writeResourceLocation(id) }, { buf, set -> buf.writeCollection(set) { b, bucket -> b.writeString(bucket) } })
		buffer.writeCollection(buckets) { buf, bucket -> buf.writeString(bucket) }
	}
}
