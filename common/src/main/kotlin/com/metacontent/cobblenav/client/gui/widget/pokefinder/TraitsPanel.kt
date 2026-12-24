package com.metacontent.cobblenav.client.gui.widget.pokefinder

import com.cobblemon.mod.common.api.abilities.Abilities
import com.cobblemon.mod.common.api.abilities.AbilityTemplate
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.api.types.ElementalTypes
import com.cobblemon.mod.common.client.gui.TypeIcon
import com.cobblemon.mod.common.client.gui.summary.widgets.SoundlessWidget
import com.cobblemon.mod.common.pokemon.Gender
import com.metacontent.cobblenav.client.CobblenavClient
import com.metacontent.cobblenav.client.gui.pokefinder.NearbySpecies
import com.metacontent.cobblenav.client.gui.pokefinder.PokefinderUi
import com.metacontent.cobblenav.client.gui.widget.TextFieldWidget
import com.metacontent.cobblenav.client.settings.pokefinder.filter.AbilityFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.AlphaFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.BucketFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.ElementalTypeFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.EvYieldFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.GenderFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.GenerationFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.LevelFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.ShinyFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.SizeFilter
import com.metacontent.cobblenav.client.settings.pokefinder.filter.UncaughtFilter
import com.metacontent.cobblenav.utils.I18nUtil.bucket
import com.metacontent.cobblenav.utils.I18nUtil.label
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Renderable
import net.minecraft.network.chat.Component

class TraitsPanel(x: Int, y: Int, width: Int) : SoundlessWidget(x, y, width, 0, Component.empty()) {
	companion object {
		const val ROW_HEIGHT = 12
		const val TYPE_HEIGHT = 18
		const val GAP = 2
		const val SECTION_GAP = 5
		const val TITLE_HEIGHT = 10
		const val MAX_ABILITY_RESULTS = 5
		const val LEVEL_ADD_WIDTH = 30
		const val GENERATIONS = 9
		private val STATS = listOf(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)
		private val SIZES = listOf("xs" to "<0.6", "s" to "<0.9", "l" to ">1.1", "xl" to ">1.4")
		private val NON_ID_CHARS = Regex("[^a-z0-9]")
	}

	private val settings = CobblenavClient.pokefinderSettings

	private val flags = listOf(
		toggle("pokefinder.trait.shiny", { settings?.find(ShinyFilter::class.java) != null }) { settings?.toggleFlag(ShinyFilter::class.java, ::ShinyFilter) },
		toggle("pokefinder.trait.alpha", { settings?.find(AlphaFilter::class.java) != null }) { settings?.toggleFlag(AlphaFilter::class.java, ::AlphaFilter) },
		toggle("pokefinder.trait.uncaught", { settings?.find(UncaughtFilter::class.java) != null }) {
			settings?.toggleFlag(UncaughtFilter::class.java, ::UncaughtFilter)
		},
	)

	private val genders = Gender.entries.map { gender ->
		toggle("pokefinder.gender.${gender.name.lowercase()}", { settings?.find(GenderFilter::class.java)?.contains(gender.name) == true }) {
			settings?.getOrAdd(GenderFilter::class.java, ::GenderFilter)?.toggle(gender.name)
		}
	}

	private val generations = (1..GENERATIONS).map { generation ->
		ToggleButton(
			width = 0,
			height = ROW_HEIGHT,
			text = Component.literal("$generation"),
			hint = label("pokefinder.hint.generation", generation),
			selected = { settings?.find(GenerationFilter::class.java)?.contains("$generation") == true },
		) { settings?.getOrAdd(GenerationFilter::class.java, ::GenerationFilter)?.toggle("$generation") }.also { addWidget(it) }
	}

	private val types = ElementalTypes.all().map { type ->
		ToggleButton(
			width = 0,
			height = TYPE_HEIGHT,
			hint = type.displayName,
			selected = { settings?.find(ElementalTypeFilter::class.java)?.contains(type.showdownId) == true },
			content = { graphics, button, selected ->
				TypeIcon(button.x + (button.width - 18) / 2, button.y, type, opacity = if (selected) 1f else 0.55f).render(graphics)
			},
		) { settings?.getOrAdd(ElementalTypeFilter::class.java, ::ElementalTypeFilter)?.toggle(type.showdownId) }.also { addWidget(it) }
	}

	private val evYields = STATS.map { stat ->
		toggle("pokefidner.ev_yield.${stat.showdownId}", { settings?.find(EvYieldFilter::class.java)?.get()?.contains(stat) == true }, label("pokefinder.hint.ev_yield")) {
			val filter = settings?.getOrAdd(EvYieldFilter::class.java, ::EvYieldFilter) ?: return@toggle
			val current = filter.get()
			filter.update(if (stat in current) current - stat else current + stat)
		}
	}

	private val sizes = SIZES.map { (key, range) ->
		toggle("pokefinder.size.$key", { settings?.find(SizeFilter::class.java)?.hasToken(range) == true }, label("pokefinder.hint.size", range)) {
			settings?.getOrAdd(SizeFilter::class.java, ::SizeFilter)?.toggleToken(range)
		}
	}

	private enum class LevelMode(val key: String) { EXACT("exact"), BELOW("below"), ABOVE("above"), BETWEEN("between") }

	private var levelMode = LevelMode.EXACT

	private val levelModes = LevelMode.entries.map { mode ->
		toggle("pokefinder.level.${mode.key}", { levelMode == mode }, label("pokefinder.level.${mode.key}.description")) { levelMode = mode }
	}

	private fun numberField(): TextFieldWidget {
		lateinit var field: TextFieldWidget
		field = TextFieldWidget(
			x = 0,
			y = 0,
			width = width,
			height = ROW_HEIGHT + 1,
			lineWidth = (width - LEVEL_ADD_WIDTH) / 2 - GAP - 6,
			lineX = 3,
			textColor = PokefinderUi.TEXT,
			onChange = { value ->
				val digits = value.filter(Char::isDigit).take(3)
				if (digits != value) field.value = digits
			},
		).also { addWidget(it) }
		return field
	}

	/** First (or only) level number; with "Between" it is the lower end. */
	val levelFrom = numberField()

	/** Upper end, only shown with "Between". */
	val levelTo = numberField()

	private val levelAdd = toggle("pokefinder.level.add", { false }, label("pokefinder.level.add.description")) { addLevel() }

	fun addLevel() {
		val from = levelFrom.value.toIntOrNull() ?: return
		val token = when (levelMode) {
			LevelMode.EXACT -> "$from"

			LevelMode.BELOW -> "<$from"

			LevelMode.ABOVE -> ">$from"

			LevelMode.BETWEEN -> {
				val to = levelTo.value.toIntOrNull() ?: return
				"${minOf(from, to)}-${maxOf(from, to)}"
			}
		}
		val filter = settings?.getOrAdd(LevelFilter::class.java, ::LevelFilter) ?: return
		if (token !in filter) filter.toggle(token)
		levelFrom.value = ""
		levelTo.value = ""
	}

	val levelFields get() = listOf(levelFrom, levelTo)

	private val hideOwned = toggle("pokefinder.ignore_owned", { settings?.ignoreOwnedPokemon == true }, label("pokefinder.ignore_owned.description")) {
		settings?.let { it.ignoreOwnedPokemon = !it.ignoreOwnedPokemon }
	}

	val abilityField = TextFieldWidget(
		x = 0,
		y = 0,
		width = width,
		height = ROW_HEIGHT + 1,
		lineWidth = width - 6,
		lineX = 3,
		textColor = PokefinderUi.TEXT,
		onChange = { rebuildAbilityResults(it) },
	).also { addWidget(it) }

	private var abilityResults: List<ToggleButton> = emptyList()

	// Bucket names arrive from the server after the screen opens, so the toggles are rebuilt when they change.
	private var bucketNames: List<String> = emptyList()
	private var buckets: List<ToggleButton> = emptyList()

	private fun rebuildBuckets() {
		bucketNames = NearbySpecies.buckets
		buckets.forEach { children.remove(it) }
		buckets = bucketNames.map { name ->
			ToggleButton(
				width = 0,
				height = ROW_HEIGHT,
				text = bucket(name),
				hint = label("pokefinder.hint.bucket"),
				selected = { settings?.find(BucketFilter::class.java)?.contains(name) == true },
			) { settings?.getOrAdd(BucketFilter::class.java, ::BucketFilter)?.toggle(name) }.also { addWidget(it) }
		}
	}

	init {
		rebuildAbilityResults("")
	}

	private fun toggle(key: String, selected: () -> Boolean, hint: Component? = null, action: () -> Unit) = ToggleButton(
		width = 0,
		height = ROW_HEIGHT,
		text = label(key),
		hint = hint,
		selected = selected,
		action = action,
	).also { addWidget(it) }

	private fun abilityName(ability: AbilityTemplate) = Component.translatable(ability.displayName).string

	private fun rebuildAbilityResults(query: String) {
		abilityResults.forEach { children.remove(it) }
		val search = query.trim().lowercase()
		val selected = settings?.find(AbilityFilter::class.java)?.values().orEmpty()
		val abilities = if (search.isEmpty()) {
			selected.mapNotNull { Abilities.get(it) }
		} else {
			val id = search.replace(NON_ID_CHARS, "")
			Abilities.all()
				.filter { it.name.contains(id) || abilityName(it).lowercase().contains(search) }
				.sortedBy { abilityName(it) }
				.take(MAX_ABILITY_RESULTS)
		}
		abilityResults = abilities.map { ability ->
			ToggleButton(
				width = width,
				height = ROW_HEIGHT,
				text = Component.translatable(ability.displayName),
				selected = { settings?.find(AbilityFilter::class.java)?.contains(ability.name) == true },
			) { settings?.getOrAdd(AbilityFilter::class.java, ::AbilityFilter)?.toggle(ability.name) }.also { addWidget(it) }
		}
	}

	private fun layoutRow(buttons: List<ToggleButton>, columns: Int, top: Int): Int {
		val columnWidth = (width - GAP * (columns - 1)) / columns
		buttons.forEachIndexed { index, button ->
			button.width = columnWidth
			button.place(x + index % columns * (columnWidth + GAP), top + index / columns * (button.height + GAP))
		}
		val rows = (buttons.size + columns - 1) / columns
		return top + rows * ((buttons.firstOrNull()?.height ?: 0) + GAP) - GAP
	}

	private fun layoutLevel(guiGraphics: GuiGraphics, start: Int): Int {
		val top = layoutRow(levelModes, 4, start) + GAP
		val between = levelMode == LevelMode.BETWEEN
		levelTo.visible = between
		val fieldWidth = if (between) (width - LEVEL_ADD_WIDTH - 2 * GAP) / 2 else width - LEVEL_ADD_WIDTH - GAP
		levelFrom.width = fieldWidth
		levelFrom.x = x
		levelFrom.y = top
		levelTo.width = fieldWidth
		levelTo.x = x + fieldWidth + GAP
		levelTo.y = top
		levelAdd.width = LEVEL_ADD_WIDTH
		levelAdd.height = levelFrom.height
		levelAdd.place(x + width - LEVEL_ADD_WIDTH, top)
		placeholder(guiGraphics, levelFrom, if (between) "pokefinder.level.from" else "pokefinder.level.value")
		if (between) placeholder(guiGraphics, levelTo, "pokefinder.level.to")
		return top + levelFrom.height
	}

	private fun placeholder(guiGraphics: GuiGraphics, field: TextFieldWidget, key: String) {
		if (field.value.isEmpty() && !field.isFocused) {
			PokefinderUi.text(guiGraphics, label(key), field.x + 3, field.y + 3, PokefinderUi.MUTED, field.width - 6, scale = 0.8f)
		}
	}

	private fun section(guiGraphics: GuiGraphics, key: String, top: Int): Int {
		PokefinderUi.sectionTitle(guiGraphics, label(key), x, top, width)
		return top + TITLE_HEIGHT
	}

	override fun renderWidget(guiGraphics: GuiGraphics, i: Int, j: Int, f: Float) {
		var top = y
		top = layoutRow(flags, 3, section(guiGraphics, "pokefinder.section.look_for", top)) + SECTION_GAP
		top = layoutRow(genders, 3, section(guiGraphics, "pokefinder.section.gender", top)) + SECTION_GAP
		top = layoutRow(generations, GENERATIONS, section(guiGraphics, "pokefinder.section.generation", top)) + SECTION_GAP
		top = layoutRow(types, 6, section(guiGraphics, "pokefinder.section.type", top)) + SECTION_GAP
		top = layoutRow(evYields, 3, section(guiGraphics, "pokefinder.section.ev_yield", top)) + SECTION_GAP
		top = layoutRow(sizes, 4, section(guiGraphics, "pokefinder.section.size", top)) + SECTION_GAP
		top = layoutLevel(guiGraphics, section(guiGraphics, "pokefinder.section.level", top)) + SECTION_GAP
		if (NearbySpecies.buckets != bucketNames) rebuildBuckets()
		if (buckets.isNotEmpty()) top = layoutRow(buckets, 2, section(guiGraphics, "pokefinder.section.bucket", top)) + SECTION_GAP

		top = section(guiGraphics, "pokefinder.section.ability", top)
		abilityField.x = x
		abilityField.y = top
		top += abilityField.height + GAP
		if (abilityField.value.isEmpty() && abilityResults.isEmpty()) {
			PokefinderUi.text(guiGraphics, label("pokefinder.ability.placeholder"), x + 3, abilityField.y + 3, PokefinderUi.MUTED, width - 6, scale = 0.8f)
		}
		top = layoutRow(abilityResults, 1, top) + SECTION_GAP

		top = layoutRow(listOf(hideOwned), 1, section(guiGraphics, "pokefinder.section.options", top))
		height = top - y

		children.forEach { (it as? Renderable)?.render(guiGraphics, i, j, f) }
	}

	fun hint(mouseX: Int, mouseY: Int): Component? = children
		.filterIsInstance<ToggleButton>()
		.firstOrNull { it.isHovered(mouseX, mouseY) }
		?.let { it.hint ?: it.message }
		?.takeUnless { it.string.isEmpty() }
}
