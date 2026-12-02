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
package net.ccbluex.liquidbounce.integration.backend

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrowserBackendSelectionTest {

    @Test
    fun `native backend is forced by explicit id`() {
        assertTrue(shouldUseNativeBackend(NATIVE_BACKEND_ID, android = false))
        assertTrue(shouldUseNativeBackend(NATIVE_BACKEND_ID, android = true))
    }

    @Test
    fun `native backend is the Android default but not the desktop default`() {
        assertTrue(shouldUseNativeBackend(null, android = true))
        assertFalse(shouldUseNativeBackend(null, android = false))
        assertFalse(shouldUseNativeBackend("cef", android = true))
    }
}
