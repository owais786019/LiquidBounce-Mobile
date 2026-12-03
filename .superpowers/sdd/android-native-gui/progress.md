# SDD ledger — plan: docs/superpowers/plans/2026-12-01-android-native-gui.md

Status: setup complete.
Verification moved to GitHub Actions per user request (`.github/workflows/android-native-gui.yml`).
Local JDK/Gradle removed; CI owns build verification.

Task 1: pending — native browser backend.
Task 2: pending — backend selection.
Task 3: pending — native ClickGUI.
Task 4: pending — native HUD.
Task 5: pending — AWT audit.
Task 6: pending — final verification.

Task 1 review:
- Spec: native BrowserBackend/Browser with no native libs — matches.
- Quality fixes applied: constructor parameter name, sortedInsert collision, detekt function-count suppression, removed Minecraft-window dependency from unit test, removed unused import.
- CI run 46864557888 pending (watch interval 2).
Task 1: complete (commits 8908f56..0148a58, review clean, CI 46866837520 passed).
Task 2: complete (commit bbf4f7c, review clean, CI 46868058804 passed).
Task 3: code complete — native ClickGUI screen (commit e4cd468).
Task 3 CI: run 47081561918 failed on 15 Kotlin compile errors + 7 detekt findings.
Task 3 fix: mc.gui.setScreen, Component.literal, graphics.drawRoundedRect extension, fold instead of ambiguous sumOf, module.bind, CharacterEvent.codepoint(), Double coercion, targeted detekt suppressions, removed constant helper. Verified by diff review; CI re-run pending.
CI cache: added npm cache keyed to src-theme/package-lock.json; Gradle setup was already cached via gradle/actions/setup-gradle@v4.
Task 3 CI: run 47084043736 compiled successfully but detekt failed on 3 ExplicitItLambdaMultipleParameters findings in fold lambdas; renamed lambda parameters and pushed follow-up.
Task 3 CI: run 47085317186 PASSED (8m23s) — compile, detekt, tests, theme build, artifacts.
Gradle best-practices audit report: /tmp/opencode/gradle-audit.md (High 4, Medium 9, Recommendation 4). Verified audit and build-fix reports against files before edits.
Gradle fixes: pinned Gradle 9.8.0-bin SHA-256 from services.gradle.org + gradle.org/release-checksums; added -Dfile.encoding=UTF-8 to org.gradle.jvmargs. Structural audit findings left unchanged pending Build Scan evidence.
Gradle fixes CI: run 47086805995 PASSED (6m58s) — checksum and UTF-8 settings verified.
Task 3: complete (commits e4cd468..656a298, CI 47086805995 passed).
Pre-flight Task 4: consumes BrowserBackendManager.backend from Task 2. Ruling: expose a selection predicate so the HUD stage can decide before the backend starts; desktop CEF path stays unchanged.
Task 4: Ruling: native HUD activation = native backend selected AND interop enabled. Existing NativeHudComponent instances keep their own render handlers; no duplicate renderer is added.
