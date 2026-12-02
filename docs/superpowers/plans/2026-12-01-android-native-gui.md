# Android Native GUI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make LiquidBounce usable on Android/Pojav-based launchers by replacing the CEF/MCEF browser GUI with a native Minecraft GUI backend.

**Architecture:** Add a `MinecraftGuiBrowserBackend` that implements the current `BrowserBackend` interface with no native dependencies. On Android it becomes the selected backend; CEF stays available for desktop. `ModuleClickGui` opens a new `NativeClickGuiScreen` directly, and a native HUD renderer replaces web HUD components when the native backend is active.

**Tech Stack:** Kotlin, Fabric, Minecraft `Screen`/`GuiGraphics`, LiquidBounce `Value`/`ModuleManager`, Gson for persisted GUI state.

**Spec:** `/tmp/opencode/liquidbounce-zalith-research.md`, `/tmp/opencode/android-incompatibilities.md`, and `https://github.com/supastishn/PojavBounce` (branch `nextgen`).

## Global Constraints

- Do not load CEF/MCEF, JCEF, GraalVM or DJL native libraries on Android.
- Keep desktop behavior unchanged: CEF remains the default when not on Android.
- Current API is v0.43.x: `BrowserBackend.supportsIncognito`, `createBrowser(..., incognito: Boolean)`, nullable `BrowserBackendManager.backend` with registered providers.
- PojavBounce is design inspiration only. Do not copy its files verbatim; implement fresh against the current v0.43 APIs and project conventions.
- Java 25 / MC 26.3 / Fabric version gates are environment requirements, not code changes.
- Verification is compile + unit tests here; on-device testing must be done by the user.

## Review Focus

- ClickGUI must still open with CEF absent — test in `ModuleClickGui` task.
- No code path may call `ThemeManager.open*()` when native backend is active — test in native HUD task.
- Native backend must satisfy the full current `Browser`/`BrowserBackend` contracts — test in backend task.
- Desktop must still select CEF — test in backend selection task.
- Persisted GUI state must not corrupt on malformed JSON — test in ClickGUI task.

---

### Task 1: Native browser backend

**Files:**
- Create: `src/main/kotlin/net/ccbluex/liquidbounce/integration/backend/backends/minecraftgui/MinecraftGuiBrowserBackend.kt`
- Create: `src/main/kotlin/net/ccbluex/liquidbounce/integration/backend/backends/minecraftgui/MinecraftGuiBrowser.kt`
- Test: `src/test/kotlin/net/ccbluex/liquidbounce/integration/backend/backends/minecraftgui/MinecraftGuiBrowserBackendTest.kt`

**Interfaces:**
- Consumes: `BrowserBackend` (`integration/backend/BrowserBackend.kt:35`), `Browser` (`integration/backend/browser/Browser.kt:28`), `TaskManager`, `BrowserViewport`, `BrowserSettings`, `InputAcceptor`.
- Produces: `MinecraftGuiBrowserBackend` selectable by `BrowserBackendManager`; browsers with `texture == null` and no-op input/reload methods.

- [ ] **Step 1: Write failing test** asserting backend has no dependencies, `start()` sets `isInitialized`, `createBrowser()` returns a `Browser` with `texture == null`, and `stop()` clears browsers.
- [ ] **Step 2: Run test; expect compile failure because classes do not exist.**
- [ ] **Step 3: Implement both classes from scratch** against the v0.43 signatures, using the fork only as a design reference for the no-dependency backend idea. Include `supportsIncognito` and the `incognito` parameter.
- [ ] **Step 4: Run test; expect PASS.**
- [ ] **Step 5: Commit** `feat: add native Minecraft browser backend`.

### Task 2: Backend selection without CEF on Android

**Files:**
- Modify: `src/main/kotlin/net/ccbluex/liquidbounce/integration/backend/BrowserBackendManager.kt:45-137`

**Interfaces:**
- Consumes: `MinecraftGuiBrowserBackend`, existing provider registry.
- Produces: `BrowserBackendManager.backend` set to native backend on Android; desktop unchanged.

- [ ] **Step 1: Write failing test** for a forced native backend id via `LB_BROWSER_BACKEND=minecraft-gui` resolving to `MinecraftGuiBrowserBackend`.
- [ ] **Step 2: Run test; expect FAIL.**
- [ ] **Step 3: Register the native provider and allow explicit selection; add Android detection so Android selects it by default. Keep CEF provider for desktop.**
- [ ] **Step 4: Run test; expect PASS; verify no CEF provider is instantiated in the forced-native case.**
- [ ] **Step 5: Commit** `feat: select native browser backend on Android`.

### Task 3: Native ClickGUI screen

**Files:**
- Create: `src/main/kotlin/net/ccbluex/liquidbounce/integration/ui/clickgui/NativeClickGuiScreen.kt`
- Modify: `src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ModuleClickGui.kt:112-121`
- Test: `src/test/kotlin/net/ccbluex/liquidbounce/integration/ui/clickgui/NativeClickGuiScreenTest.kt`

**Interfaces:**
- Consumes: `ModuleCategories`, `ModuleManager`, `Value<T>`, `GuiGraphics`, `FontRenderer`, `ConfigSystem.rootFolder`.
- Produces: `NativeClickGuiScreen()`, opened by `ModuleClickGui.onEnabled()` when native backend active.

- [ ] **Step 1: Write failing tests** for module filtering by category, search query filtering, and malformed saved-state JSON being ignored without throwing.
- [ ] **Step 2: Run tests; expect FAIL.**
- [ ] **Step 3: Implement a new `NativeClickGuiScreen` from scratch**, inspired by the fork's feature set (category panels, settings controls, search, scrolling, Gson persistence); use current module/value APIs and project styling.
- [ ] **Step 4: Modify `ModuleClickGui.onEnabled()`** to open `NativeClickGuiScreen()` when `BrowserBackendManager.backend is MinecraftGuiBrowserBackend`, before the existing browser-screen branch.
- [ ] **Step 5: Run tests; expect PASS.**
- [ ] **Step 6: Commit** `feat: add native ClickGUI screen`.

### Task 4: Native HUD instead of web HUD

**Files:**
- Create: `src/main/kotlin/net/ccbluex/liquidbounce/integration/theme/component/NativeHudRenderer.kt`
- Modify: `src/main/kotlin/net/ccbluex/liquidbounce/LiquidBounce.kt:424-431`
- Test: `src/test/kotlin/net/ccbluex/liquidbounce/integration/theme/component/NativeHudRendererTest.kt`

**Interfaces:**
- Consumes: native component registry from PojavBounce (`registerNativeComponents`), `HudComponentManager`.
- Produces: native HUD registered only when native backend is active; no `ThemeManager.open*()` call in that mode.

- [ ] **Step 1: Write failing test** asserting native components are registered only for the native backend and web theme init is skipped.
- [ ] **Step 2: Run test; expect FAIL.**
- [ ] **Step 3: Implement native component registrations/renderer from scratch**, inspired by the fork's approach, and wire the condition into `prepareGuiStage()` after `BrowserBackendManager` initialization.
- [ ] **Step 4: Run test; expect PASS.**
- [ ] **Step 5: Commit** `feat: add native HUD for Android backend`.

### Task 5: Android font/color compatibility (AWT audit)

**Files:**
- Audit: `src/main/kotlin/net/ccbluex/liquidbounce/render/font/FontManager.kt:36,80-82,127-134`, `FontFace.kt:91-123`, `GlyphPage.kt:26-35`, `Color4b.kt:24`, `ColorUtils.kt:22,52`, `ModuleStorageESP.kt:86`

**Interfaces:**
- Consumes: existing font rendering pipeline and `Color4b`.
- Produces: a documented decision — either confirm the Android JRE supplies these `java.awt` classes, or replace the AWT-dependent font/color paths with non-AWT equivalents.

- [ ] **Step 1: Write a failing test or compile probe** that exercises font loading and `Color4b` conversion on a JRE without `java.desktop`.
- [ ] **Step 2: Run it; record the exact failure.**
- [ ] **Step 3: Either add a non-AWT fallback for font/color handling or document that the target JRE provides them**, citing the evidence.
- [ ] **Step 4: Run the probe again; expect PASS or a signed-off exception.**
- [ ] **Step 5: Commit** `fix: handle AWT font/color dependencies on Android`.

### Task 6: Verification and on-device checklist

**Files:**
- Create: `docs/android-testing.md`

- [ ] **Step 1: Run `./gradlew test` and `./gradlew build`; expect PASS.**
- [ ] **Step 2: Write checklist**: install on Zalith with MC 26.3 Fabric profile; confirm no `libcef.so` error; open ClickGUI via module; toggle module; edit setting; verify HUD; verify state persists after restart.
- [ ] **Step 3: Commit** `docs: add Android verification checklist`.

## GUI Design Reference (from rendered upstream theme)

Captured from the built `src-theme` with mocked interop data:
- `/root/opencode-clickgui.png` — collapsed ClickGUI
- `/root/opencode-clickgui-expanded.png` — category expanded
- `/root/opencode-clickgui-panel.png` — module settings expanded

Visual language to reproduce in the native `Screen`:
- Overlay: translucent dark scrim over the game (~60% black).
- Panels: near-black `#0B0B0B` rectangles, ~8 px corner radius, ~2 px inset blue accent line at bottom edge.
- Accent: `#4677FF` (LiquidBounce blue). Active tab pill and selected controls use it.
- Top center: pill tab switcher — `ClickGUI` (active: blue outline) / `HUD Editor`.
- Search: full-width rounded black field with grey placeholder "Search".
- Category rows: icon + label + `+` / `−` expand button; modules appear indented beneath.
- Module rows: name + right chevron for settings; active name in accent blue.
- Settings: blue toggle knob; slim sliders with blue thumb and numeric value/suffix; choice button filled blue with `>`; text field with blue underline.
- Typography: Inter, white primary text, grey secondary text, compact 11–14 px rows.
