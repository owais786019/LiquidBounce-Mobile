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
Task 3: pending — native ClickGUI screen.
