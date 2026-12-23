package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.DaftarRoute
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "daftar_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val accentKey = stringPreferencesKey("accent_palette")
    private val fontScaleKey = floatPreferencesKey("font_scale")
    private val cameraFabXKey = floatPreferencesKey("camera_fab_x_fraction")
    private val cameraFabYKey = floatPreferencesKey("camera_fab_y_fraction")
    private val pinnedProductsKey = stringPreferencesKey("pinned_product_order")
    private val bottomBarRoutesKey = stringPreferencesKey("custom_bottom_bar_routes")

    val themeMode: Flow<ThemeMode> = context.themeDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        enumValues<ThemeMode>().firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val accentPalette: Flow<AppColorPalette> = context.themeDataStore.data.map { prefs ->
        val raw = prefs[accentKey]
        enumValues<AppColorPalette>().firstOrNull { it.name == raw } ?: AppColorPalette.EMERALD
    }

    val fontScale: Flow<Float> = context.themeDataStore.data.map { prefs ->
        (prefs[fontScaleKey] ?: 1.0f).coerceIn(0.85f, 1.30f)
    }

    val cameraFabPosition: Flow<Pair<Float, Float>?> = context.themeDataStore.data.map { prefs ->
        val x = prefs[cameraFabXKey]
        val y = prefs[cameraFabYKey]
        if (x != null && y != null) {
            x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f)
        } else {
            null
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setAccentPalette(palette: AppColorPalette) {
        context.themeDataStore.edit { prefs ->
            prefs[accentKey] = palette.name
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.themeDataStore.edit { prefs ->
            prefs[fontScaleKey] = scale.coerceIn(0.85f, 1.30f)
        }
    }

    suspend fun setCameraFabPosition(xFraction: Float, yFraction: Float) {
        context.themeDataStore.edit { prefs ->
            prefs[cameraFabXKey] = xFraction.coerceIn(0f, 1f)
            prefs[cameraFabYKey] = yFraction.coerceIn(0f, 1f)
        }
    }

    val pinnedProductIds: Flow<List<String>> = context.themeDataStore.data.map { prefs ->
        val raw = prefs[pinnedProductsKey].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    suspend fun togglePinnedProduct(productId: String) {
        val clean = productId.trim()
        if (clean.isEmpty()) return
        context.themeDataStore.edit { prefs ->
            val current = prefs[pinnedProductsKey].orEmpty()
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (current.contains(clean)) {
                current.removeAll { it == clean }
            } else {
                current.add(clean)
            }
            prefs[pinnedProductsKey] = current.distinct().joinToString("\n")
        }
    }

    suspend fun clearPinnedProducts() {
        context.themeDataStore.edit { prefs ->
            prefs.remove(pinnedProductsKey)
        }
    }

    private val weightShortcutsKey = stringPreferencesKey("weight_quick_shortcuts")

    val weightQuickShortcuts: Flow<List<WeightQuickShortcut>> = context.themeDataStore.data.map { prefs ->
        parseWeightShortcuts(prefs[weightShortcutsKey].orEmpty())
    }

    suspend fun addWeightQuickShortcut(productId: String, amount: Double): Boolean {
        val cleanPid = productId.trim()
        val cleanAmount = round2(amount)
        if (cleanPid.isEmpty() || cleanAmount <= 0.0) return false
        var added = false
        context.themeDataStore.edit { prefs ->
            val current = parseWeightShortcuts(prefs[weightShortcutsKey].orEmpty()).toMutableList()
            val exists = current.any {
                it.productId == cleanPid && kotlin.math.abs(it.amount - cleanAmount) < 0.005
            }
            if (!exists) {
                val id = "${System.currentTimeMillis()}_${current.size}"
                current.add(WeightQuickShortcut(id = id, productId = cleanPid, amount = cleanAmount))
                prefs[weightShortcutsKey] = serializeWeightShortcuts(current)
                added = true
            }
        }
        return added
    }

    suspend fun removeWeightQuickShortcut(id: String) {
        context.themeDataStore.edit { prefs ->
            val updated = parseWeightShortcuts(prefs[weightShortcutsKey].orEmpty())
                .filterNot { it.id == id }
            if (updated.isEmpty()) prefs.remove(weightShortcutsKey)
            else prefs[weightShortcutsKey] = serializeWeightShortcuts(updated)
        }
    }

    suspend fun clearWeightQuickShortcuts() {
        context.themeDataStore.edit { prefs ->
            prefs.remove(weightShortcutsKey)
        }
    }

    val bottomBarRoutes: Flow<List<DaftarRoute>> = context.themeDataStore.data.map { prefs ->
        parseBottomBarRoutes(prefs[bottomBarRoutesKey].orEmpty())
    }

    suspend fun setBottomBarRoutes(routes: List<DaftarRoute>) {
        val sanitized = sanitizeBottomBarRoutes(routes)
        context.themeDataStore.edit { prefs ->
            prefs[bottomBarRoutesKey] = sanitized.joinToString(",") { it.name }
        }
    }

    suspend fun resetBottomBarRoutes() {
        context.themeDataStore.edit { prefs ->
            prefs.remove(bottomBarRoutesKey)
        }
    }

    companion object {
        val DefaultBottomBarRoutes: List<DaftarRoute> = listOf(
            DaftarRoute.HOME,
            DaftarRoute.PRODUCTS,
            DaftarRoute.INVOICES,
            DaftarRoute.CUSTOMERS,
        )

        val CustomizableBottomBarPool: List<DaftarRoute> = listOf(
            DaftarRoute.HOME,
            DaftarRoute.PRODUCTS,
            DaftarRoute.INVOICES,
            DaftarRoute.CUSTOMERS,
            DaftarRoute.SUPPLIERS,
            DaftarRoute.PURCHASES,
            DaftarRoute.VOUCHERS,
            DaftarRoute.ACCOUNTS,
            DaftarRoute.REPORTS,
            DaftarRoute.AUDIT_LOG,
            DaftarRoute.SETTINGS,
        )

        private fun sanitizeBottomBarRoutes(routes: List<DaftarRoute>): List<DaftarRoute> {
            val valid = routes.filter { it in CustomizableBottomBarPool }.distinct().toMutableList()
            for (fallback in DefaultBottomBarRoutes) {
                if (valid.size >= 4) break
                if (fallback !in valid) valid.add(fallback)
            }
            for (extra in CustomizableBottomBarPool) {
                if (valid.size >= 4) break
                if (extra !in valid) valid.add(extra)
            }
            return valid.take(4)
        }

        private fun parseBottomBarRoutes(raw: String): List<DaftarRoute> {
            if (raw.isBlank()) return DefaultBottomBarRoutes
            val parsed = raw.split(",")
                .mapNotNull { name -> enumValues<DaftarRoute>().firstOrNull { it.name == name.trim() } }
            return sanitizeBottomBarRoutes(parsed)
        }
    }
}

data class WeightQuickShortcut(
    val id: String,
    val productId: String,
    val amount: Double,
)

private fun parseWeightShortcuts(raw: String): List<WeightQuickShortcut> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence()
        .mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size != 3) return@mapNotNull null
            val id = parts[0].trim()
            val pid = parts[1].trim()
            val amt = parts[2].trim().toDoubleOrNull() ?: return@mapNotNull null
            if (id.isEmpty() || pid.isEmpty() || amt <= 0.0) return@mapNotNull null
            WeightQuickShortcut(id = id, productId = pid, amount = round2(amt))
        }
        .toList()
}

private fun serializeWeightShortcuts(items: List<WeightQuickShortcut>): String =
    items.joinToString("\n") { "${it.id}\t${it.productId}\t${round2(it.amount)}" }
