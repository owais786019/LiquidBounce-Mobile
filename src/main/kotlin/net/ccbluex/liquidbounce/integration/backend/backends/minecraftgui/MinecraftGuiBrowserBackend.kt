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
package net.ccbluex.liquidbounce.integration.backend.backends.minecraftgui

import net.ccbluex.liquidbounce.integration.backend.BrowserBackend
import net.ccbluex.liquidbounce.integration.backend.browser.Browser
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserSettings
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserViewport
import net.ccbluex.liquidbounce.integration.backend.input.InputAcceptor
import net.ccbluex.liquidbounce.integration.task.TaskManager
import net.ccbluex.liquidbounce.utils.kotlin.sortedInsert

/**
 * Browser backend that needs no browser engine and no native libraries.
 *
 * Tabs are logical only: the native screens render themselves through Minecraft's GUI system,
 * so this backend never produces a texture for the browser renderer to draw.
 */
class MinecraftGuiBrowserBackend : BrowserBackend {

    private val tabs = mutableListOf<MinecraftGuiBrowser>()

    private var running = false

    override val isInitialized: Boolean
        get() = running

    override val browsers: List<Browser>
        get() = tabs

    override val supportsIncognito: Boolean
        get() = false

    override fun makeDependenciesAvailable(taskManager: TaskManager, whenAvailable: () -> Unit) {
        whenAvailable()
    }

    override fun start() {
        running = true
    }

    override fun stop() {
        tabs.toList().forEach { it.close() }
        tabs.clear()
        running = false
    }

    override fun update() {
        // Native screens run their own update loop; nothing to pump here.
    }

    override fun createBrowser(
        url: String,
        position: BrowserViewport,
        settings: BrowserSettings,
        priority: Short,
        incognito: Boolean,
        inputAcceptor: InputAcceptor?
    ): Browser = createNativeBrowser(url, position, settings, priority, incognito, inputAcceptor)

    internal fun createNativeBrowser(
        url: String,
        position: BrowserViewport,
        settings: BrowserSettings? = null,
        priority: Short = 0,
        incognito: Boolean = false,
        inputAcceptor: InputAcceptor? = null
    ): Browser = MinecraftGuiBrowser(
        backend = this,
        url = url,
        viewport = position,
        settings = settings,
        priority = priority,
        incognito = incognito,
        inputAcceptor = inputAcceptor
    ).also { tabs.sortedInsert(it, MinecraftGuiBrowser::priority) }

    internal fun removeTab(tab: MinecraftGuiBrowser) {
        tabs.remove(tab)
    }
}
