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

import net.ccbluex.liquidbounce.integration.backend.BrowserTexture
import net.ccbluex.liquidbounce.integration.backend.browser.Browser
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserSettings
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserState
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserViewport
import net.ccbluex.liquidbounce.integration.backend.input.InputAcceptor
import net.ccbluex.liquidbounce.integration.backend.input.InputHandler

/**
 * Logical browser tab backed by a native Minecraft screen.
 *
 * It deliberately has no texture: rendering and input belong to the screen that is open.
 */
@Suppress("TooManyFunctions")
class MinecraftGuiBrowser(
    private val backend: MinecraftGuiBrowserBackend,
    url: String,
    viewport: BrowserViewport,
    @Suppress("UNUSED_PARAMETER") private val settings: BrowserSettings?,
    override var priority: Short = 0,
    incognito: Boolean = false,
    @Suppress("UNUSED_PARAMETER") inputAcceptor: InputAcceptor? = null
) : Browser, InputHandler {

    override val isInitialized: Boolean
        get() = backend.isInitialized

    override val state: BrowserState
        get() = BrowserState.Stateless

    override var viewport: BrowserViewport = viewport

    override var visible: Boolean = true

    override val isIncognito: Boolean = incognito

    override var url: String = url

    override val texture: BrowserTexture?
        get() = null

    override fun forceReload() = Unit

    override fun reload() = Unit

    override fun goForward() = Unit

    override fun goBack() = Unit

    override fun update(width: Int, height: Int) {
        if (viewport.fullScreen && (viewport.width != width || viewport.height != height)) {
            viewport = viewport.copy(width = width, height = height)
        }
    }

    override fun invalidate() = Unit

    override fun close() {
        backend.removeTab(this)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, mouseButton: Int) = Unit

    override fun mouseReleased(mouseX: Double, mouseY: Double, mouseButton: Int) = Unit

    override fun mouseMoved(mouseX: Double, mouseY: Double) = Unit

    override fun mouseScrolled(mouseX: Double, mouseY: Double, delta: Double) = Unit

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int) = Unit

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int) = Unit

    override fun charTyped(codepoint: Int) = Unit

    override fun toString(): String = "MinecraftGuiBrowser(url='$url', priority=$priority)"
}
