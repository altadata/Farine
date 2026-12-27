# Plan de Implementación — Parte B: Implementación e Instalación (Farine)

1. **Cambios de código:**
   - Actualizar `NewRecipeDraftState` y `NewRecipeScreen.kt` (`pieceCount`, `unitWeightGrams`, `createFreshRecipeDraft`, `focusRequester`).
   - Añadir `parsePieceCount` y `parseUnitWeightGrams` en `RecipePersistenceBridge.kt`.
   - Añadir `prepareNewRecipeFromDashboard` y `capitalizeHeaderField` en `HomeFlowIntegration.kt`.
   - Conectar el reseteo en `RecetarioApp.kt`.
2. **Compilación y pruebas:**
   `.\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug`
3. **Instalación y arranque:**
   `adb install -r -d app\build\outputs\apk\debug\app-debug.apk`
   `adb shell am force-stop com.app.farine`
   `adb shell am start -W -n com.app.farine/.MainActivity`
4. **Control de versiones:**
   Registrar documentación, hacer `git commit` y `git push origin main`.
