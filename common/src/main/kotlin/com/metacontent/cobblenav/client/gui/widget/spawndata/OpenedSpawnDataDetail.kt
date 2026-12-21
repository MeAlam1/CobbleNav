package com.metacontent.cobblenav.client.gui.widget.spawndata

import com.cobblemon.mod.common.client.render.drawScaledTextJustifiedRight
import com.metacontent.cobblenav.client.CobblenavClient
import com.metacontent.cobblenav.client.gui.widget.button.IconButton
import com.metacontent.cobblenav.client.settings.pokefinder.filter.PokemonPropertiesFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.RadarFilter
import com.metacontent.cobblenav.spawndata.resultdata.PokemonSpawnResultData
import com.metacontent.cobblenav.client.gui.widget.layout.TableView
import com.metacontent.cobblenav.client.gui.widget.layout.scrollable.ScrollableView
import com.metacontent.cobblenav.client.gui.widget.stateful.WidgetState
import com.metacontent.cobblenav.utils.I18nUtil.label
import com.metacontent.cobblenav.utils.extensions.gui
import com.metacontent.cobblenav.utils.extensions.pushAndPop
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.network.chat.Component
import net.minecraft.util.FastColor
import org.joml.Vector3d
import org.joml.Vector3f

class OpenedSpawnDataDetail(statefulWidget: SpawnDataDetailWidget, x: Int, y: Int) :
	WidgetState<SpawnDataDetailWidget>(
		statefulWidget,
		x,
		y,
		SpawnDataDetailWidget.WIDTH,
		SpawnDataDetailWidget.HEIGHT,
		label("opened_spawn_data_details"),
	) {
	companion object {
		const val BUTTON_WIDTH: Int = 17
		const val BUTTON_HEIGHT: Int = 23
		val NEXT = gui("button/next_button_big")
		val PREV = gui("button/prev_button_big")
		val POKEFINDER = gui("button/pokefinder_button")
		const val POKEFINDER_WIDTH = 15
		const val POKEFINDER_HEIGHT = 16
	}

	private val tableView =
		TableView<AbstractWidget>(
			x = statefulWidget.sectionX,
			y = statefulWidget.sectionY,
			width = SpawnDataDetailWidget.SECTION_WIDTH,
			columns = 1,
			verticalGap = 2f,
			horizontalGap = 0f,
		).also { statefulWidget.displayer.selectedData?.let { data -> it.add(data.dataWidgets) } }
	private val scrollableView =
		ScrollableView(
			x = statefulWidget.menuX,
			y = statefulWidget.sectionY,
			width = SpawnDataDetailWidget.MENU_WIDTH,
			height = SpawnDataDetailWidget.SCROLLABLE_HEIGHT,
			scissorSpreading = 7,
			child = tableView,
		).also { addWidget(it) }
	private val prevButton =
		IconButton(
			pX = x + (statefulWidget.width - SpawnDataDetailWidget.MENU_WIDTH) / 2 - 75,
			pY = y + (height - BUTTON_HEIGHT) / 2,
			pWidth = BUTTON_WIDTH,
			pHeight = BUTTON_HEIGHT,
			action = { checkButtons(statefulWidget.displayer.switchData(-1)) },
			texture = PREV,
		).also { addWidget(it) }
	private val nextButton =
		IconButton(
			pX = x + (statefulWidget.width - SpawnDataDetailWidget.MENU_WIDTH) / 2 + 75 - BUTTON_WIDTH,
			pY = y + (height - BUTTON_HEIGHT) / 2,
			pWidth = BUTTON_WIDTH,
			pHeight = BUTTON_HEIGHT,
			action = { checkButtons(statefulWidget.displayer.switchData(1)) },
			texture = NEXT,
		).also { addWidget(it) }

	private val pokefinderButton =
		IconButton(
			pX = x + 5,
			pY = y + 5,
			pWidth = POKEFINDER_WIDTH,
			pHeight = POKEFINDER_HEIGHT,
			action = {
				val properties = selectedProperties() ?: return@IconButton
				val settings = CobblenavClient.pokefinderSettings ?: return@IconButton
				val replace = CobblenavClient.config.pokenavButtonReplacesFilters
				if (replace) settings.clearFilters()
				settings.addFilter(PokemonPropertiesFilter().apply { update(properties) })
				statefulWidget.pokenavScreen.notifications.add(label(if (replace) "notification.pokefinder_replaced" else "notification.pokefinder_updated"))
			},
			texture = POKEFINDER,
		).also { addWidget(it) }

	/** The exact spawn properties (species, form, aspects...) of the shown spawn, or null if it is not a single Pokémon. */
	private fun selectedProperties(): String? =
		(statefulWidget.displayer.selectedData?.result as? PokemonSpawnResultData)?.originalProperties?.asString()?.takeIf { it.isNotBlank() }

	/** True when pressing the button would change nothing: in replace mode only if this is the sole active filter. */
	private fun alreadyTracked(properties: String): Boolean {
		val active = CobblenavClient.pokefinderSettings?.getFilters()?.filter { it.isActive() }.orEmpty()
		val isThis = { filter: RadarFilter -> filter is PokemonPropertiesFilter && filter.asString() == properties }
		return if (CobblenavClient.config.pokenavButtonReplacesFilters) active.size == 1 && isThis(active[0]) else active.any(isThis)
	}

	init {
		addWidget(statefulWidget.closeButton)
		statefulWidget.displayer.selectedData?.let { data ->
			statefulWidget.displayer.displayedData?.indexOf(data)?.let { index ->
				checkButtons(index)
			}
		}
		statefulWidget.pokenavScreen.blockWidgets = true
	}

	override fun renderWidget(guiGraphics: GuiGraphics, i: Int, j: Int, f: Float) {
		if (!statefulWidget.displayer.isDataSelected()) {
			removeWidget(statefulWidget.closeButton)
			removeWidget(scrollableView)
			removeWidget(prevButton)
			removeWidget(nextButton)
			removeWidget(pokefinderButton)
			statefulWidget.changeState(ClosedSpawnDataDetail(statefulWidget, x, y))
		}

		statefulWidget.displayer.selectedData?.dataWidgets?.let {
			tableView.clear()
			tableView.add(it)
		}

		val poseStack = guiGraphics.pose()

		statefulWidget.renderMenu(guiGraphics, i, j, f)

		val scale = 5f
		poseStack.pushAndPop(
			scale = Vector3f(scale, scale, scale),
		) {
			statefulWidget.displayer.selectedData?.result?.drawResult(
				poseStack = poseStack,
				x = (x + (statefulWidget.width - SpawnDataDetailWidget.MENU_WIDTH) / 2) / scale,
				y = (y + 20) / scale,
				z = 0f / scale,
				delta = f / 10,
			)
		}

		poseStack.pushAndPop(
			translate = Vector3d(0.0, 0.0, 10.0),
		) {
			drawScaledTextJustifiedRight(
				context = guiGraphics,
				text = Component.literal(statefulWidget.displayer.selectedData?.id ?: ""),
				x = statefulWidget.menuX + SpawnDataDetailWidget.MENU_WIDTH - 1,
				y = y + statefulWidget.height - 4 - Minecraft.getInstance().font.lineHeight * 0.5f,
				scaleX = 1f,
				scaleY = 0.5f,
				colour = FastColor.ARGB32.color(40, 99, 125, 138),
			)
			scrollableView.render(guiGraphics, i, j, f)
			prevButton.render(guiGraphics, i, j, f)
			nextButton.render(guiGraphics, i, j, f)
			val properties = selectedProperties()
			pokefinderButton.disabled = CobblenavClient.pokefinderSettings == null || properties == null || alreadyTracked(properties)
			pokefinderButton.render(guiGraphics, i, j, f)
		}
	}

	private fun checkButtons(currentIndex: Int) {
		prevButton.disabled = currentIndex <= 0
		nextButton.disabled = currentIndex >= (statefulWidget.displayer.displayedData?.size ?: 0) - 1
	}
}
