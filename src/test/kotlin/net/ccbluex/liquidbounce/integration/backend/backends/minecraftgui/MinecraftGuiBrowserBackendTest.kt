/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package net.ccbluex.liquidbounce.integration.backend.backends.minecraftgui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.EmptyCoroutineContext
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserSettings
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserState
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserViewport
import net.ccbluex.liquidbounce.integration.task.TaskManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MinecraftGuiBrowserBackendTest {

    private val taskManager = TaskManager(CoroutineScope(EmptyCoroutineContext))

    @Test
    fun `backend has no dependencies and starts without native libraries`() {
        val backend = MinecraftGuiBrowserBackend()
        var ready = false

        backend.makeDependenciesAvailable(taskManager) { ready = true }

        assertTrue(ready)
        assertFalse(backend.isInitialized)
        assertFalse(backend.supportsIncognito)

        backend.start()

        assertTrue(backend.isInitialized)
    }

    @Test
    fun `created tabs have no texture and are removed on close`() {
        val backend = MinecraftGuiBrowserBackend().apply { start() }
        val settings = BrowserSettings(0) { }
        val viewport = BrowserViewport(0, 0, 100, 100)

        val first = backend.createBrowser("clickgui", viewport, settings, priority = 1)
        val second = backend.createBrowser("hud", viewport, settings, priority = 2)

        assertEquals(2, backend.browsers.size)
        assertEquals(1, first.priority)
        assertEquals(BrowserState.Stateless, first.state)
        assertNull(first.texture)

        first.close()

        assertEquals(listOf(second), backend.browsers)

        backend.stop()

        assertFalse(backend.isInitialized)
        assertTrue(backend.browsers.isEmpty())
    }
}
