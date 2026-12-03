/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidBounce is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidBounce. If not, see <https://www.gnu.org/licenses/>.
 */
package net.ccbluex.liquidbounce.integration.ui.clickgui

import com.google.gson.GsonBuilder
import com.mojang.blaze3d.platform.InputConstants
import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.config.types.RangedValue
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.ValueType
import net.ccbluex.liquidbounce.config.types.group.ModeValueGroup
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.config.types.group.ValueGroup
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.ModuleCategory
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.render.FontManager
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.client.mc
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import net.minecraft.util.ARGB
import java.io.File

/**
 * Native ClickGUI that uses Minecraft's own GUI renderer instead of a browser.
 *
 * All module settings stay reachable: groups expand, modes cycle, numbers and ranges use sliders,
 * booleans toggle and text values can be edited with the keyboard.
 */
@Suppress(
    "TooManyFunctions", "LongMethod", "LongParameterList", "MagicNumber",
    "CognitiveComplexMethod", "ReturnCount"
)
class NativeClickGuiScreen : Screen(Component.literal("ClickGUI")) {

    private data class ClickArea(
        val x1: Float, val y1: Float, val x2: Float, val y2: Float, val action: () -> Unit
    ) {
        fun contains(x: Double, y: Double) = x >= x1 && x <= x2 && y >= y1 && y <= y2
    }

    private class Panel(
        val category: ModuleCategory,
        var x: Float = 0f,
        var y: Float = 0f,
        var expanded: Boolean = true,
        var scroll: Int = 0
    )

    private data class SavedState(
        val panels: Map<String, List<Float>> = emptyMap(),
        val expanded: Map<String, Boolean> = emptyMap(),
        val modules: Map<String, Boolean> = emptyMap()
    )

    private val panels = mutableListOf<Panel>()
    private val clickAreas = mutableListOf<ClickArea>()
    private val openModules = mutableSetOf<String>()
    private val openGroups = mutableSetOf<String>()

    private var search = ""
    private var editingSearch = false
    private var editingValue: Value<*>? = null
    private var editingText = ""

    private val stateFile: File
        get() = File(ConfigSystem.rootFolder, "clickgui_state.json")

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun init() {
        super.init()
        loadState()

        if (panels.isEmpty()) {
            ModuleCategories.entries.forEach { category ->
                panels += Panel(category, expanded = true)
            }
        }

        layoutPanels()
        clickAreas.clear()
    }

    private fun layoutPanels() {
        val width = 180f
        val gap = 10f
        val columns = maxOf(1, (this.width - 20) / (width + gap).toInt())
        panels.forEachIndexed { index, panel ->
            panel.x = 10f + (index % columns) * (width + gap)
            if (panel.y == 0f) {
                panel.y = 52f + (index / columns) * 24f
            }
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        clickAreas.clear()

        graphics.fill(0, 0, width, height, ARGB.color(150, 0, 0, 0))
        drawSearch(graphics)

        panels.forEach { panel ->
            drawPanel(graphics, panel)
        }
    }

    private fun drawSearch(graphics: GuiGraphicsExtractor) {
        graphics.drawRoundedRect(
            10f, 10f, width - 10f, 42f, 8f,
            fillColor = Color4b(20, 20, 20, 255),
            outlineColor = Color4b(70, 70, 70, 255)
        )
        text(graphics, if (search.isEmpty()) "Search" else search, 20f, 18f,
            if (search.isEmpty()) GREY else WHITE)
        clickAreas += ClickArea(10f, 10f, width - 10f, 42f) {
            editingSearch = true
            editingValue = null
        }
    }

    private fun drawPanel(graphics: GuiGraphicsExtractor, panel: Panel) {
        val modules = ModuleManager.filter { it.category === panel.category && !it.hidden && matchesSearch(it) }
        val x1 = panel.x
        val x2 = x1 + PANEL_WIDTH
        val y1 = panel.y - panel.scroll

        val bodyHeight = if (panel.expanded) {
            HEADER_HEIGHT + modules.fold(0f) { acc, module -> acc + MODULE_HEIGHT + settingsHeight(module) } + 8f
        } else {
            HEADER_HEIGHT
        }
        val y2 = y1 + bodyHeight

        graphics.drawRoundedRect(x1, y1, x2, y2, 6f, fillColor = PANEL_BG)
        graphics.fill(x1.toInt(), y2.toInt() - 2, x2.toInt(), y2.toInt(), ACCENT_ARGB)
        text(graphics, panel.category.tag, x1 + 10f, y1 + 4f, WHITE)
        val toggleLabel = if (panel.expanded) "-" else "+"
        text(graphics, toggleLabel, x2 - 18f, y1 + 4f, ACCENT)
        clickAreas += ClickArea(x1, y1, x2, y1 + HEADER_HEIGHT) { panel.expanded = !panel.expanded }

        if (!panel.expanded) return

        var y = y1 + HEADER_HEIGHT
        modules.forEach { module ->
            text(graphics, module.name, x1 + 10f, y + 2f, if (module.enabled) ACCENT else WHITE)
            val bind = module.bind.boundKey.displayName.string
            if (bind.isNotBlank() && bind != "None") {
                text(graphics, bind, x2 - 54f, y + 2f, GREY)
            }
            clickAreas += ClickArea(x1, y, x2 - 24f, y + MODULE_HEIGHT) {
                module.enabled = !module.enabled
            }

            val expanded = module.name in openModules
            text(graphics, if (expanded) "v" else ">", x2 - 18f, y + 2f, GREY)
            clickAreas += ClickArea(x2 - 24f, y, x2, y + MODULE_HEIGHT) {
                if (expanded) openModules -= module.name else openModules += module.name
            }
            y += MODULE_HEIGHT

            if (expanded) {
                module.inner.filter { it.name != "Enabled" && visible(it) }.forEach { value ->
                    y += drawValue(graphics, value, x1 + 10f, y, PANEL_WIDTH - 20f, 1)
                }
                y += 4f
            }
        }
    }

    private fun settingsHeight(module: ClientModule): Float {
        if (module.name !in openModules) return 0f
        return module.inner.filter { it.name != "Enabled" && visible(it) }
            .fold(0f) { acc, value -> acc + valueHeight(value, 1) } + 4f
    }

    private fun valueHeight(value: Value<*>, depth: Int): Float {
        val line = 13f
        return if (value is ValueGroup && value.name in openGroups) {
            line + value.inner.filter(::visible).fold(0f) { acc, child -> acc + valueHeight(child, depth + 1) }
        } else {
            line
        }
    }

    private fun drawValue(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
        depth: Int
    ): Float {
        val indent = x + depth * 6f
        val label = value.name

        if (value is ToggleableValueGroup) {
            drawToggle(graphics, indent, y, width, label, value.enabled) { value.enabled = !value.enabled }
            if (!value.enabled || value.name !in openGroups) return 13f
            clickAreas += ClickArea(indent, y, indent + width, y + 13f) {
                if (value.name in openGroups) openGroups -= value.name else openGroups += value.name
            }
            var childY = y + 13f
            value.inner.filter { it.name != "Enabled" && visible(it) }.forEach { child ->
                childY += drawValue(graphics, child, indent, childY, width - 6f, depth + 1)
            }
            return childY - y
        }

        if (value is ValueGroup) {
            val expanded = value.name in openGroups
            text(graphics, "${if (expanded) "v" else ">"} $label", indent, y, WHITE)
            clickAreas += ClickArea(indent, y, indent + width, y + 13f) {
                if (expanded) openGroups -= value.name else openGroups += value.name
            }
            if (!expanded) return 13f
            var childY = y + 13f
            value.inner.filter(::visible).forEach { child ->
                childY += drawValue(graphics, child, indent, childY, width - 6f, depth + 1)
            }
            return childY - y
        }

        when (value.valueType) {
            ValueType.BOOLEAN -> {
                val enabled = value.get() as? Boolean == true
                drawToggle(graphics, indent, y, width, label, enabled) {
                    @Suppress("UNCHECKED_CAST")
                    (value as Value<Boolean>).set(!enabled)
                }
            }

            ValueType.FLOAT, ValueType.INT, ValueType.FLOAT_RANGE, ValueType.INT_RANGE -> {
                val shown = value.get()?.toString().orEmpty()
                text(graphics, "$label: $shown", indent, y, WHITE)
                if (value is RangedValue<*>) {
                    drawSlider(graphics, indent, y + 11f, width - 4f, value)
                }
            }

            ValueType.TEXT -> {
                val shown = if (editingValue === value) editingText else value.get()?.toString().orEmpty()
                text(graphics, "$label: $shown", indent, y, WHITE)
                clickAreas += ClickArea(indent, y, indent + width, y + 13f) {
                    editingValue = value
                    editingText = shown
                    editingSearch = false
                }
            }

            ValueType.CHOICE -> {
                val mode = value as? ModeValueGroup<*>
                val current = mode?.activeMode?.tag ?: value.get()?.toString().orEmpty()
                text(graphics, "$label: $current", indent, y, ACCENT)
                clickAreas += ClickArea(indent, y, indent + width, y + 13f) {
                    if (mode != null && mode.modes.isNotEmpty()) {
                        val next = (mode.modes.indexOf(mode.activeMode) + 1) % mode.modes.size
                        runCatching { mode.setByString(mode.modes[next].tag) }
                    }
                }
            }

            else -> {
                text(graphics, "$label: ${value.get()?.toString().orEmpty()}", indent, y, GREY)
            }
        }

        return 13f
    }

    private fun drawToggle(
        graphics: GuiGraphicsExtractor,
        x: Float,
        y: Float,
        width: Float,
        label: String,
        enabled: Boolean,
        action: () -> Unit
    ) {
        text(graphics, label, x, y, if (enabled) ACCENT else WHITE)
        val trackX = x + width - 24f
        graphics.drawRoundedRect(trackX, y, trackX + 22f, y + 11f, 5f,
            fillColor = if (enabled) ACCENT_DARK else Color4b(70, 70, 70, 255))
        val knobX = if (enabled) trackX + 12f else trackX + 1f
        graphics.drawRoundedRect(knobX, y + 1f, knobX + 9f, y + 10f, 4f,
            fillColor = if (enabled) ACCENT else Color4b(200, 200, 200, 255))
        clickAreas += ClickArea(x, y, x + width, y + 13f, action)
    }

    private fun drawSlider(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, value: RangedValue<*>) {
        val bounds = numericRange(value.range) ?: return
        val current = (value.get() as? Number)?.toDouble() ?: bounds.first
        val fraction = ((current - bounds.first) / (bounds.second - bounds.first)).coerceIn(0.0, 1.0)
        graphics.fill(x.toInt(), y.toInt(), (x + width).toInt(), (y + 2).toInt(), TRACK_ARGB)
        graphics.fill(x.toInt(), y.toInt(), (x + width * fraction).toInt(), (y + 2).toInt(), ACCENT_ARGB)
        clickAreas += ClickArea(x, y - 4f, x + width, y + 6f) {
            val clickX = mouseXGui.coerceIn(x.toDouble(), (x + width).toDouble())
            val next = bounds.first + (clickX - x) / width * (bounds.second - bounds.first)
            runCatching { value.setByString(formatNumber(next, value.valueType)) }
        }
    }

    private var mouseXGui = 0.0

    override fun mouseClicked(click: MouseButtonEvent, doubled: Boolean): Boolean {
        mouseXGui = click.x
        val clicked = clickAreas.asReversed().firstOrNull { it.contains(click.x, click.y) }
        if (clicked != null) {
            clicked.action()
            return true
        }
        editingSearch = false
        editingValue = null
        return super.mouseClicked(click, doubled)
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        horizontalAmount: Double,
        verticalAmount: Double
    ): Boolean {
        val panel = panels.firstOrNull {
            mouseX >= it.x && mouseX <= it.x + PANEL_WIDTH && mouseY >= it.y && mouseY < it.y + 240f
        }
        if (panel != null) {
            panel.scroll = (panel.scroll - verticalAmount.toInt() * 12).coerceAtLeast(0)
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun keyPressed(input: KeyEvent): Boolean {
        if (input.key == InputConstants.KEY_ESCAPE) {
            if (editingValue != null || editingSearch) {
                editingValue = null
                editingSearch = false
                return true
            }
            mc.gui.setScreen(null)
            return true
        }

        if (editingValue != null || editingSearch) {
            if (input.key == InputConstants.KEY_RETURN) {
                commitEditing()
                return true
            }
            if (input.key == InputConstants.KEY_BACKSPACE) {
                if (editingSearch) search = search.dropLast(1) else editingText = editingText.dropLast(1)
                return true
            }
            return true
        }

        return super.keyPressed(input)
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        val character = event.codepoint().toChar()
        if (editingSearch) {
            search += character
            return true
        }
        if (editingValue != null) {
            editingText += character
            return true
        }
        return super.charTyped(event)
    }

    private fun commitEditing() {
        editingValue?.let { value ->
            runCatching { value.setByString(editingText) }
        }
        editingValue = null
        editingSearch = false
    }

    override fun removed() {
        saveState()
        super.removed()
    }

    private fun matchesSearch(module: ClientModule): Boolean {
        if (search.isBlank()) return true
        return module.name.contains(search, ignoreCase = true) ||
            module.aliases.any { it.contains(search, ignoreCase = true) }
    }

    private fun visible(value: Value<*>): Boolean =
        !value.notAnOption && value.visibleCondition.asBoolean

    private fun text(graphics: GuiGraphicsExtractor, value: String, x: Float, y: Float, color: Color4b) {
        FontManager.FONT_RENDERER.draw(graphics, Component.literal(value), x, y, color, scale = 0.5f)
    }

    private fun numericRange(range: ClosedRange<*>?): Pair<Double, Double>? = when (range) {
        is IntRange -> range.first.toDouble() to range.last.toDouble()
        is ClosedRange<*> -> when (val start = range.start) {
            is Number -> {
                val end = (range.endInclusive as? Number)?.toDouble() ?: return null
                start.toDouble() to end
            }
            else -> null
        }
        else -> null
    }

    private fun formatNumber(value: Double, type: ValueType): String =
        if (type == ValueType.INT || type == ValueType.INT_RANGE) {
            value.toInt().toString()
        } else {
            value.toString()
        }

    private fun loadState() {
        runCatching {
            if (!stateFile.exists()) return
            val state = gson.fromJson(stateFile.readText(), SavedState::class.java) ?: return
            state.panels.forEach { (tag, pos) ->
                panels.firstOrNull { it.category.tag == tag }?.apply {
                    x = pos.getOrNull(0) ?: x
                    y = pos.getOrNull(1) ?: y
                }
            }
            state.expanded.forEach { (tag, value) ->
                panels.firstOrNull { it.category.tag == tag }?.expanded = value
            }
            state.modules.forEach { (name, value) ->
                if (value) openModules += name else openModules -= name
            }
        }
    }

    private fun saveState() {
        runCatching {
            val state = SavedState(
                panels = panels.associate { it.category.tag to listOf(it.x, it.y) },
                expanded = panels.associate { it.category.tag to it.expanded },
                modules = openModules.associateWith { true }
            )
            stateFile.writeText(gson.toJson(state))
        }
    }

    private companion object {
        const val PANEL_WIDTH = 180f
        const val HEADER_HEIGHT = 20f
        const val MODULE_HEIGHT = 15f
        val WHITE = Color4b(255, 255, 255, 255)
        val GREY = Color4b(170, 170, 170, 255)
        val ACCENT = Color4b(102, 153, 255, 255)
        val ACCENT_DARK = Color4b(50, 80, 150, 255)
        val PANEL_BG = Color4b(16, 16, 16, 245)
        val ACCENT_ARGB = ARGB.color(255, 70, 119, 255)
        val TRACK_ARGB = ARGB.color(255, 70, 70, 70)
    }
}
