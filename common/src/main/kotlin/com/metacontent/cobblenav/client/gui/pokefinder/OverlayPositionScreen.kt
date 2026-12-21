package com.metacontent.cobblenav.client.gui.pokefinder

import com.metacontent.cobblenav.client.CobblenavClient
import com.metacontent.cobblenav.config.OverlayAnchor
import com.metacontent.cobblenav.config.OverlayLayout
import com.metacontent.cobblenav.item.Pokefinder
import com.metacontent.cobblenav.utils.I18nUtil.label
import com.metacontent.cobblenav.utils.extensions.fillWithOutline
import com.metacontent.cobblenav.utils.extensions.pushAndPop
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.CycleButton
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import org.joml.Vector3f
import org.lwjgl.glfw.GLFW
import kotlin.math.max
import kotlin.math.roundToInt

/** Drag the PokéFinder overlay anywhere; it is saved as the nearest screen corner plus an offset, so it stays put across resolutions. */
class OverlayPositionScreen(private val parent: Screen?) : Screen(label("overlay_editor")) {
	companion object {
		const val BUTTON_WIDTH = 100
		const val BUTTON_HEIGHT = 20
		const val MIN_SCALE = 0.25f
		const val MAX_SCALE = 3f
		const val SCALE_STEP = 0.05f
	}

	private val config = CobblenavClient.config
	private var dragging = false
	private var grabX = 0.0
	private var grabY = 0.0

	private val scale get() = config.pokefinderOverlayScale
	private val size get() = PokefinderOverlay.size(config.pokefinderOverlayLayout)
	private fun origin(): Pair<Int, Int> {
		val (w, h) = size
		return PokefinderOverlay.origin(config, w, h, minecraft?.player?.mainHandItem?.item is Pokefinder || minecraft?.player == null)
	}

	override fun init() {
		val left = width / 2 - BUTTON_WIDTH * 3 / 2 - 4
		val top = height / 2 - BUTTON_HEIGHT / 2
		addRenderableWidget(
			CycleButton.builder<OverlayLayout> { Component.literal(it.name) }
				.withValues(OverlayLayout.entries)
				.withInitialValue(config.pokefinderOverlayLayout)
				.create(left, top, BUTTON_WIDTH, BUTTON_HEIGHT, label("overlay_editor.shape")) { _, value ->
					val (x, y) = origin()
					config.pokefinderOverlayLayout = value
					moveTo(x, y)
				},
		)
		addRenderableWidget(
			Button.builder(label("reset")) {
				config.pokefinderOverlayAnchor = OverlayAnchor.AUTO
				config.pokefinderOverlayOffsetX = 10
				config.pokefinderOverlayOffsetY = 10
				config.pokefinderOverlayScale = 1f
			}.bounds(left + BUTTON_WIDTH + 4, top, BUTTON_WIDTH, BUTTON_HEIGHT).build(),
		)
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE) { onClose() }.bounds(left + 2 * (BUTTON_WIDTH + 4), top, BUTTON_WIDTH, BUTTON_HEIGHT).build())
	}

	/** Places the overlay's top-left at [x], [y] (overlay space), clamped on screen, and stores it relative to the closest corner. */
	private fun moveTo(x: Int, y: Int) {
		val (w, h) = size
		val screenW = (minecraft!!.window.guiScaledWidth / scale).toInt()
		val screenH = (minecraft!!.window.guiScaledHeight / scale).toInt()
		val left = x.coerceIn(0, max(0, screenW - w))
		val top = y.coerceIn(0, max(0, screenH - h))
		val right = left + w / 2 > screenW / 2
		val bottom = top + h / 2 > screenH / 2
		config.pokefinderOverlayAnchor = when {
			bottom && right -> OverlayAnchor.BOTTOM_RIGHT
			bottom -> OverlayAnchor.BOTTOM_LEFT
			right -> OverlayAnchor.TOP_RIGHT
			else -> OverlayAnchor.TOP_LEFT
		}
		config.pokefinderOverlayOffsetX = if (right) screenW - w - left else left
		config.pokefinderOverlayOffsetY = if (bottom) screenH - h - top else top
	}

	private fun isOverOverlay(mouseX: Double, mouseY: Double): Boolean {
		val (x, y) = origin()
		val (w, h) = size
		val mx = mouseX / scale
		val my = mouseY / scale
		return mx >= x && mx < x + w && my >= y && my < y + h
	}

	override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
		if (super.mouseClicked(mouseX, mouseY, button)) return true
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !isOverOverlay(mouseX, mouseY)) return false
		val (x, y) = origin()
		dragging = true
		grabX = mouseX / scale - x
		grabY = mouseY / scale - y
		return true
	}

	override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
		if (!dragging) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
		moveTo((mouseX / scale - grabX).roundToInt(), (mouseY / scale - grabY).roundToInt())
		return true
	}

	override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
		dragging = false
		return super.mouseReleased(mouseX, mouseY, button)
	}

	override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
		val (x, y) = origin()
		val centerX = (x + size.first / 2f) * scale
		val centerY = (y + size.second / 2f) * scale
		val steps = (scale / SCALE_STEP).roundToInt() + if (scrollY > 0) 1 else -1
		config.pokefinderOverlayScale = (steps * SCALE_STEP).coerceIn(MIN_SCALE, MAX_SCALE)
		// Grow and shrink around the overlay's centre instead of its anchored corner.
		moveTo((centerX / scale - size.first / 2f).roundToInt(), (centerY / scale - size.second / 2f).roundToInt())
		return true
	}

	override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
		val step = if (hasShiftDown()) 10 else 1
		val (dx, dy) = when (keyCode) {
			GLFW.GLFW_KEY_LEFT -> -step to 0
			GLFW.GLFW_KEY_RIGHT -> step to 0
			GLFW.GLFW_KEY_UP -> 0 to -step
			GLFW.GLFW_KEY_DOWN -> 0 to step
			else -> return super.keyPressed(keyCode, scanCode, modifiers)
		}
		val (x, y) = origin()
		moveTo(x + dx, y + dy)
		return true
	}

	// In a world, show the game behind the editor so the overlay can be lined up with the real HUD.
	override fun renderBackground(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		if (minecraft?.level == null) super.renderBackground(guiGraphics, mouseX, mouseY, partialTick)
	}

	override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		super.render(guiGraphics, mouseX, mouseY, partialTick)
		val (x, y) = origin()
		val (w, h) = size
		val active = dragging || isOverOverlay(mouseX.toDouble(), mouseY.toDouble())
		guiGraphics.pose().pushAndPop(scale = Vector3f(scale, scale, 1f)) {
			guiGraphics.fillWithOutline(x, y, x + w, y + h, PokefinderOverlay.PANEL, if (active) PokefinderUi.ACCENT else PokefinderUi.OUTLINE)
			guiGraphics.fill(x + 1, y + 1, x + w - 1, y + PokefinderOverlay.HEADER_HEIGHT, PokefinderOverlay.HEADER)
			PokefinderUi.text(guiGraphics, label("pokefinder"), x + 4, y + 4, scale = PokefinderOverlay.TITLE_SCALE, shadow = true)
			PokefinderUi.text(guiGraphics, label("overlay_editor.drag"), x + w / 2f, y + h / 2f, PokefinderUi.MUTED, w - 8, centered = true, scale = 0.8f)
		}

		PokefinderUi.text(guiGraphics, label("overlay_editor.help"), width / 2, height / 2 - BUTTON_HEIGHT - 12, centered = true, shadow = true)
		val status = label(
			"overlay_editor.status",
			config.pokefinderOverlayAnchor.name,
			config.pokefinderOverlayOffsetX,
			config.pokefinderOverlayOffsetY,
			"%.2f".format(scale),
		)
		PokefinderUi.text(guiGraphics, status, width / 2, height / 2 + BUTTON_HEIGHT, PokefinderUi.MUTED, centered = true, shadow = true)
	}

	override fun onClose() {
		config.save()
		minecraft?.setScreen(parent)
	}
}
