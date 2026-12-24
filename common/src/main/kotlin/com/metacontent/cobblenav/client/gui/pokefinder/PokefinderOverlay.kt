package com.metacontent.cobblenav.client.gui.pokefinder

import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import com.cobblemon.mod.common.pokemon.Species
import com.metacontent.cobblenav.CobbleNav
import com.metacontent.cobblenav.client.CobblenavClient
import com.metacontent.cobblenav.client.settings.pokefinder.filter.BucketFilter
import com.metacontent.cobblenav.config.ClientCobblenavConfig
import com.metacontent.cobblenav.config.OverlayAnchor
import com.metacontent.cobblenav.config.OverlayLayout
import com.metacontent.cobblenav.item.Pokefinder
import com.metacontent.cobblenav.utils.I18nUtil.label
import com.metacontent.cobblenav.utils.extensions.drawPokemon
import com.metacontent.cobblenav.utils.extensions.fillWithOutline
import com.metacontent.cobblenav.utils.extensions.pushAndPop
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.util.FastColor
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import java.util.WeakHashMap
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class PokefinderOverlay {
	companion object {
		const val HEADER_HEIGHT = 14
		const val RADAR_RADIUS = 40
		const val RADAR_CENTER_X = 4 + RADAR_RADIUS
		const val RADAR_CENTER_Y = HEADER_HEIGHT + 3 + RADAR_RADIUS
		const val RADAR_BOTTOM = RADAR_CENTER_Y + RADAR_RADIUS
		const val NARROW_WIDTH = 2 * RADAR_CENTER_X
		const val INFO_WIDTH = 75
		const val INFO_HEIGHT = 46
		const val TITLE_SCALE = 0.85f
		const val RADIUS = 128.0
		const val RADAR_RANGE = RADIUS / 2
		const val DOT_SIZE = 3
		const val MODEL_SIZE = 11
		const val MODEL_SIZE_OUTSIDE = 7

		const val MODEL_SCALE_RATIO = 1 / 2f
		const val MODEL_CENTER_RATIO = 4 / 3f
		const val TEXT_SCALE = 0.7f
		const val SMALL_TEXT_SCALE = 0.5f

		val PANEL = FastColor.ARGB32.color(210, 24, 52, 72)
		val HEADER = FastColor.ARGB32.color(235, 44, 92, 124)
		private val RADAR = FastColor.ARGB32.color(150, 0, 0, 0)
		private val RING = FastColor.ARGB32.color(55, 255, 255, 255)
		private val SHINY = FastColor.ARGB32.color(255, 255, 120, 200)
		private const val BUCKET_REFRESH_TICKS = 200L

		/** Overlay width and height in unscaled GUI pixels. */
		fun size(layout: OverlayLayout): Pair<Int, Int> = when (layout) {
			OverlayLayout.HORIZONTAL -> NARROW_WIDTH + 3 + INFO_WIDTH + 4 to RADAR_BOTTOM + 4
			OverlayLayout.VERTICAL -> NARROW_WIDTH to RADAR_BOTTOM + 5 + INFO_HEIGHT + 3
			OverlayLayout.COMPACT -> NARROW_WIDTH to RADAR_BOTTOM + 4
		}

		/** Top-left corner, in GUI pixels divided by the overlay scale (the space the overlay is drawn in). */
		fun origin(config: ClientCobblenavConfig, width: Int, height: Int, inMainHand: Boolean): Pair<Int, Int> {
			val window = Minecraft.getInstance().window
			val anchor = config.pokefinderOverlayAnchor
			val right = when (anchor) {
				OverlayAnchor.AUTO -> inMainHand
				OverlayAnchor.TOP_RIGHT, OverlayAnchor.BOTTOM_RIGHT -> true
				OverlayAnchor.TOP_LEFT, OverlayAnchor.BOTTOM_LEFT -> false
			}
			val bottom = anchor == OverlayAnchor.AUTO || anchor == OverlayAnchor.BOTTOM_LEFT || anchor == OverlayAnchor.BOTTOM_RIGHT
			val scale = config.pokefinderOverlayScale
			val x = if (right) (window.guiScaledWidth / scale).toInt() - width - config.pokefinderOverlayOffsetX else config.pokefinderOverlayOffsetX
			val y = if (bottom) (window.guiScaledHeight / scale).toInt() - height - config.pokefinderOverlayOffsetY else config.pokefinderOverlayOffsetY
			return x to y
		}

		private val CARDINALS = listOf("N" to Vec3(0.0, 0.0, -1.0), "E" to Vec3(1.0, 0.0, 0.0), "S" to Vec3(0.0, 0.0, 1.0), "W" to Vec3(-1.0, 0.0, 0.0))
	}

	private val minecraft = Minecraft.getInstance()
	private var cachedTick = Long.MIN_VALUE
	private var cachedEntities = emptyList<PokemonEntity>()
	private var nearest: PokemonEntity? = null
	private val modelStates = WeakHashMap<PokemonEntity, FloatingState>()
	private val brokenModels = hashSetOf<Species>()

	fun render(guiGraphics: GuiGraphics, deltaTracker: DeltaTracker) {
		val settings = CobblenavClient.pokefinderSettings ?: return
		val player = minecraft.player ?: return
		val level = minecraft.level ?: return
		val pos = player.position()

		if (level.gameTime != cachedTick) {
			cachedTick = level.gameTime
			cachedEntities = level.getEntitiesOfClass(PokemonEntity::class.java, AABB.ofSize(pos, RADIUS, RADIUS, RADIUS)) { settings.test(it) }
			nearest = cachedEntities.minByOrNull { it.distanceToSqr(player) }
			if (level.gameTime % BUCKET_REFRESH_TICKS == 0L && settings.find(BucketFilter::class.java)?.isActive() == true) NearbySpecies.refresh()
		}

		val config = CobblenavClient.config
		val scale = config.pokefinderOverlayScale
		val layout = config.pokefinderOverlayLayout
		val (width, height) = size(layout)
		val (x, y) = origin(config, width, height, player.mainHandItem.item is Pokefinder)
		val angle = Math.toRadians(180.0 - player.rotationVector.y)

		guiGraphics.pose().pushAndPop(scale = Vector3f(scale, scale, 1f)) {
			guiGraphics.fillWithOutline(x, y, x + width, y + height, PANEL, PokefinderUi.OUTLINE)
			guiGraphics.fill(x + 1, y + 1, x + width - 1, y + HEADER_HEIGHT, HEADER)
			PokefinderUi.text(guiGraphics, label("pokefinder"), x + 4, y + 4, scale = TITLE_SCALE, shadow = true)
			val found = label("pokefinder.overlay.found", cachedEntities.count { !it.isRemoved })
			PokefinderUi.text(guiGraphics, found, x + width - 4 - minecraft.font.width(found) * TEXT_SCALE, y + 5, PokefinderUi.ACCENT, scale = TEXT_SCALE)

			renderRadar(guiGraphics, x + RADAR_CENTER_X, y + RADAR_CENTER_Y, pos, angle, settings.hasActiveFilters(), deltaTracker.realtimeDeltaTicks)
			when (layout) {
				OverlayLayout.HORIZONTAL -> renderInfo(guiGraphics, x + NARROW_WIDTH + 3, y + HEADER_HEIGHT + 4, INFO_WIDTH, y + height, player)
				OverlayLayout.VERTICAL -> renderInfo(guiGraphics, x + 4, y + RADAR_BOTTOM + 5, width - 8, y + height, player)
				OverlayLayout.COMPACT -> {}
			}
		}
	}

	private fun rotate(vec: Vec3, angle: Double): Pair<Double, Double> =
		(vec.x * cos(angle) - vec.z * sin(angle)) to (vec.x * sin(angle) + vec.z * cos(angle))

	private fun renderRadar(guiGraphics: GuiGraphics, centerX: Int, centerY: Int, pos: Vec3, angle: Double, filtered: Boolean, delta: Float) {
		fillCircle(guiGraphics, centerX, centerY, RADAR_RADIUS, RADAR)
		ring(guiGraphics, centerX, centerY, RADAR_RADIUS, PokefinderUi.OUTLINE)
		ring(guiGraphics, centerX, centerY, RADAR_RADIUS * 2 / 3, RING)
		ring(guiGraphics, centerX, centerY, RADAR_RADIUS / 3, RING)
		guiGraphics.fill(centerX - RADAR_RADIUS + 1, centerY, centerX + RADAR_RADIUS - 1, centerY + 1, RING)
		guiGraphics.fill(centerX, centerY - RADAR_RADIUS + 1, centerX + 1, centerY + RADAR_RADIUS - 1, RING)

		CARDINALS.forEach { (letter, direction) ->
			val (dx, dy) = rotate(direction, angle)
			PokefinderUi.text(
				guiGraphics,
				Component.literal(letter),
				centerX + dx * (RADAR_RADIUS - 5),
				centerY + dy * (RADAR_RADIUS - 5) - 2,
				if (letter == "N") PokefinderUi.DANGER else PokefinderUi.MUTED,
				centered = true,
				scale = SMALL_TEXT_SCALE,
			)
		}

		val showNames = CobblenavClient.config.enableDisplayOfNamesOnRadar
		val showModels = CobblenavClient.config.enablePokemonModelsOnRadar
		cachedEntities.forEach { entity ->
			if (entity.isRemoved) return@forEach
			val (rawX, rawY) = rotate(pos.vectorTo(entity.position()), angle)
			var dotX = rawX / RADAR_RANGE * RADAR_RADIUS
			var dotY = rawY / RADAR_RANGE * RADAR_RADIUS
			val distance = hypot(dotX, dotY)
			val outside = distance > RADAR_RADIUS - 2
			val asModel = showModels && entity.pokemon.species !in brokenModels
			val size = if (!asModel) {
				DOT_SIZE
			} else if (outside) {
				MODEL_SIZE_OUTSIDE
			} else {
				MODEL_SIZE
			}
			val maxDistance = RADAR_RADIUS - (size + 1) / 2
			if (distance > maxDistance) {
				dotX *= maxDistance / distance
				dotY *= maxDistance / distance
			}
			val color = when {
				entity.pokemon.shiny -> SHINY
				filtered -> PokefinderUi.ACCENT
				else -> PokefinderUi.TEXT
			}
			val left = centerX + dotX.roundToInt() - size / 2
			val top = centerY + dotY.roundToInt() - size / 2
			if (asModel) {
				renderModel(guiGraphics, entity, left + size / 2f, top + size / 2f, size * MODEL_SCALE_RATIO, delta)
			} else {
				guiGraphics.fill(left, top, left + size, top + size, if (outside) (color and 0x00FFFFFF) or (0x80 shl 24) else color)
			}
			if (entity == nearest) guiGraphics.renderOutline(left - 1, top - 1, size + 2, size + 2, if (asModel) color else PokefinderUi.TEXT)
			if (showNames && !outside) {
				PokefinderUi.text(guiGraphics, entity.pokemon.getDisplayName(), left + size / 2f, top + size + 1, PokefinderUi.TEXT, centered = true, scale = SMALL_TEXT_SCALE)
			}
		}

		guiGraphics.fill(centerX, centerY - 2, centerX + 1, centerY - 1, PokefinderUi.TEXT)
		guiGraphics.fill(centerX - 1, centerY - 1, centerX + 2, centerY, PokefinderUi.TEXT)
		guiGraphics.fill(centerX - 2, centerY, centerX + 3, centerY + 1, PokefinderUi.TEXT)
	}

	private fun renderModel(guiGraphics: GuiGraphics, entity: PokemonEntity, centerX: Float, centerY: Float, scale: Float, delta: Float) {
		val species = entity.pokemon.species
		try {
			drawPokemon(
				poseStack = guiGraphics.pose(),
				pokemon = RenderablePokemon(species, entity.aspects),
				x = centerX,
				y = centerY - scale * MODEL_CENTER_RATIO,
				delta = delta,
				state = modelStates.getOrPut(entity) { FloatingState() },
				scale = scale,
			)
		} catch (e: Exception) {
			brokenModels += species
			CobbleNav.LOGGER.error("Could not render {} on the PokéFinder radar", species.resourceIdentifier, e)
		}
	}

	private fun renderInfo(guiGraphics: GuiGraphics, x: Int, y: Int, width: Int, panelBottom: Int, player: Player) {
		val block = player.blockPosition()
		val coords = Component.empty()
		listOf("X" to block.x, "Y" to block.y, "Z" to block.z).forEachIndexed { index, (axis, value) ->
			coords.append(Component.literal(if (index == 0) "$axis " else "  $axis ").withColor(PokefinderUi.MUTED))
			coords.append(Component.literal(value.toString()).withColor(PokefinderUi.TEXT))
		}
		var top = y
		PokefinderUi.text(guiGraphics, coords, x, top, PokefinderUi.TEXT, width, scale = TEXT_SCALE)
		top += 8

		top += 3
		guiGraphics.fill(x, top, x + width, top + 1, PokefinderUi.OUTLINE)
		top += 4
		PokefinderUi.text(guiGraphics, label("pokefinder.overlay.nearest"), x, top, PokefinderUi.MUTED, scale = SMALL_TEXT_SCALE)
		top += 6
		val target = nearest?.takeUnless { it.isRemoved }
		if (target == null) {
			PokefinderUi.text(guiGraphics, label("pokefinder.overlay.none"), x, top, PokefinderUi.TEXT, width, scale = TEXT_SCALE)
		} else {
			PokefinderUi.text(guiGraphics, target.pokemon.getDisplayName(), x, top, if (target.pokemon.shiny) SHINY else PokefinderUi.TEXT, width, scale = TEXT_SCALE)
			top += 8
			val distance = sqrt(block.distSqr(target.blockPosition())).roundToInt()
			PokefinderUi.text(guiGraphics, label("pokefinder.overlay.distance", distance), x, top, PokefinderUi.ACCENT, width, scale = TEXT_SCALE)
		}

		PokefinderUi.text(guiGraphics, Component.literal("v${CobbleNav.version}"), x, panelBottom - 7, PokefinderUi.MUTED, width, scale = SMALL_TEXT_SCALE)
	}

	/** Half-width, in pixels, of row [dy] of a circle centred on a pixel corner; fill and ring share it so they line up exactly. */
	private fun halfSpan(radius: Int, dy: Int): Int {
		if (dy < -radius || dy >= radius) return 0
		return sqrt((radius * radius - (dy + 0.5) * (dy + 0.5)).coerceAtLeast(0.0)).roundToInt()
	}

	private fun fillCircle(guiGraphics: GuiGraphics, centerX: Int, centerY: Int, radius: Int, color: Int) {
		for (dy in -radius until radius) {
			val half = halfSpan(radius, dy)
			guiGraphics.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1, color)
		}
	}

	/** One-pixel ring covering exactly the outer edge of [fillCircle] with the same radius, so nothing leaks past it. */
	private fun ring(guiGraphics: GuiGraphics, centerX: Int, centerY: Int, radius: Int, color: Int) {
		for (dy in -radius until radius) {
			val outer = halfSpan(radius, dy)
			val inner = halfSpan(radius - 1, dy)
			if (outer <= inner) continue
			guiGraphics.fill(centerX - outer, centerY + dy, centerX - inner, centerY + dy + 1, color)
			guiGraphics.fill(centerX + inner, centerY + dy, centerX + outer, centerY + dy + 1, color)
		}
	}
}
