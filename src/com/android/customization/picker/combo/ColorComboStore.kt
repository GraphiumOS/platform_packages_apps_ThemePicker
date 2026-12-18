/*
 * Copyright (C) 2026 GraphiumOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.customization.picker.combo

import android.content.Context
import android.provider.Settings
import android.content.theming.ThemeStyle
import com.android.customization.model.color.ColorProviderUtil
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.roundToInt
import kotlin.random.Random

/** Three colors that are applied together, each as the hue (0..360) of a color. */
data class ColorCombo(val first: Float, val second: Float, val third: Float) {
    val hues: List<Float>
        get() = listOf(first, second, third)

    fun withHue(index: Int, hue: Float): ColorCombo =
        when (index) {
            0 -> copy(first = hue)
            1 -> copy(second = hue)
            else -> copy(third = hue)
        }

    fun serialize(): String = hues.joinToString(",") { it.roundToInt().toString() }

    companion object {
        fun parse(value: String): ColorCombo? {
            val parts = value.split(",").mapNotNull { it.trim().toFloatOrNull() }
            return if (parts.size == 3) ColorCombo(parts[0], parts[1], parts[2]) else null
        }

        /** A group of three colors that go well together: analogous, split or triad. */
        fun generate(random: Random = Random.Default): ColorCombo {
            val base = random.nextFloat() * 360f
            val offsets =
                listOf(
                    floatArrayOf(30f, 60f), // analogous
                    floatArrayOf(150f, 210f), // split complementary
                    floatArrayOf(120f, 240f), // triad
                    floatArrayOf(60f, 180f),
                )[random.nextInt(4)]
            return ColorCombo(base, wrap(base + offsets[0]), wrap(base + offsets[1]))
        }

        fun wrap(hue: Float): Float = ((hue % 360f) + 360f) % 360f
    }
}

/** The combos that were saved, and the one that is applied. */
class ColorComboStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("color_combos", Context.MODE_PRIVATE)

    fun saved(): List<ColorCombo> =
        (prefs.getString(KEY_SAVED, "") ?: "").split(";").mapNotNull { ColorCombo.parse(it) }

    fun save(combo: ColorCombo): List<ColorCombo> {
        val list = (saved() - combo) + combo
        return list.takeLast(MAX_SAVED).also { write(it) }
    }

    fun delete(combo: ColorCombo): List<ColorCombo> = (saved() - combo).also { write(it) }

    private fun write(list: List<ColorCombo>) {
        prefs.edit().putString(KEY_SAVED, list.joinToString(";") { it.serialize() }).apply()
    }

    /** The combo that is set now. Falls back to colors close to the primary one. */
    fun current(): ColorCombo {
        val json = readSetting()
        fun hueOf(key: String): Float? =
            json.optString(key).takeIf { it.isNotEmpty() }?.let { hex ->
                runCatching {
                        ColorProviderUtil.colorIntToHue(
                            android.graphics.Color.parseColor("#" + hex.removePrefix("#"))
                        )
                    }
                    .getOrNull()
                    ?.toFloat()
            }
        val first = hueOf(PALETTE) ?: 210f
        return ColorCombo(
            first,
            hueOf(SEED_SECONDARY) ?: ColorCombo.wrap(first + 30f),
            hueOf(SEED_TERTIARY) ?: ColorCombo.wrap(first + 60f),
        )
    }

    /**
     * Applies all three colors in one write, so that the status bar, the lock screen, the home
     * screen and the apps change together.
     */
    fun apply(combo: ColorCombo): Boolean {
        val json = readSetting()
        fun hex(hue: Float) =
            String.format("%06X", 0xFFFFFF and ColorProviderUtil.hueToColorInt(hue.toDouble()))
        json.put(PALETTE, hex(combo.first))
        json.put(ACCENT, hex(combo.first))
        json.put(SEED_SECONDARY, hex(combo.second))
        json.put(SEED_TERTIARY, hex(combo.third))
        json.put(ColorProviderUtil.OVERLAY_COLOR_SOURCE, ColorProviderUtil.COLOR_SOURCE_PRESET)
        if (!json.has(ColorProviderUtil.OVERLAY_THEME_STYLE)) {
            json.put(ColorProviderUtil.OVERLAY_THEME_STYLE, ThemeStyle.toString(ThemeStyle.TONAL_SPOT))
        }
        json.remove(ColorProviderUtil.OVERLAY_COLOR_INDEX)
        json.remove(ColorProviderUtil.OVERLAY_COLOR_BOTH)
        return Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            json.toString(),
        )
    }

    /**
     * The colors of the combo that is applied, as stored: the primary, secondary and tertiary
     * color without the #. Null when what is applied is not a combo.
     */
    fun appliedHexes(): List<String>? {
        val json = readSetting()
        val hexes = listOf(PALETTE, SEED_SECONDARY, SEED_TERTIARY).map { json.optString(it) }
        return hexes.takeIf { list -> list.all { it.isNotEmpty() } }?.map { it.uppercase() }
    }

    /** Writes the packages of a color option that carries a combo, with its style. */
    fun applyPackages(packages: Map<String, String?>, style: Int): Boolean {
        val json = readSetting()
        listOf(PALETTE, ACCENT, SEED_SECONDARY, SEED_TERTIARY).forEach { json.remove(it) }
        packages.forEach { (key, value) -> if (value != null) json.put(key, value) }
        json.put(ColorProviderUtil.OVERLAY_COLOR_SOURCE, ColorProviderUtil.COLOR_SOURCE_PRESET)
        json.put(ColorProviderUtil.OVERLAY_THEME_STYLE, ThemeStyle.toString(style))
        json.remove(ColorProviderUtil.OVERLAY_COLOR_INDEX)
        json.remove(ColorProviderUtil.OVERLAY_COLOR_BOTH)
        return Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            json.toString(),
        )
    }

    private fun readSetting(): JSONObject =
        try {
            JSONObject(
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                ) ?: "{}"
            )
        } catch (e: JSONException) {
            JSONObject()
        }

    companion object {
        private const val KEY_SAVED = "saved"
        private const val MAX_SAVED = 12
        const val PALETTE = "android.theme.customization.system_palette"
        const val ACCENT = "android.theme.customization.accent_color"
        const val SEED_SECONDARY = "android.theme.customization.seed_secondary"
        const val SEED_TERTIARY = "android.theme.customization.seed_tertiary"
    }
}

/** The colors of a combo as stored, without the #. */
fun ColorCombo.hexes(): List<String> =
    hues.map { String.format("%06X", 0xFFFFFF and ColorProviderUtil.hueToColorInt(it.toDouble())) }

/**
 * A combo as a color option of the color picker, so that it is previewed, shown as selected and
 * applied like the colors that come from the wallpaper.
 */
fun ColorCombo.toColorOption(
    @ThemeStyle.Type style: Int = ThemeStyle.TONAL_SPOT
): com.android.customization.model.color.ColorOptionImpl {
    val seeds = hues.map { ColorProviderUtil.hueToColorInt(it.toDouble()) }
    val hexes = hexes()
    fun preview(dark: Boolean) =
        ColorProviderUtil.getColorPreview(
            colorScheme =
                com.android.systemui.monet.ColorScheme(seeds[0], dark, style, 0.0, seeds[1], seeds[2]),
            // The three color swatch of the wallpaper colors
            colorSource = ColorProviderUtil.COLOR_SOURCE_HOME,
            darkTheme = dark,
        )
    val packages =
        mapOf(
            ColorStoreKeys.PALETTE to hexes[0],
            ColorStoreKeys.ACCENT to hexes[0],
            ColorStoreKeys.SEED_SECONDARY to hexes[1],
            ColorStoreKeys.SEED_TERTIARY to hexes[2],
        )
    return com.android.customization.model.color.ColorOptionImpl(
        title = "Saved combo",
        source = ColorProviderUtil.COLOR_SOURCE_PRESET,
        seedColors = listOf(seeds[0]),
        style = style,
        overlayPackages = packages,
        previewInfo =
            com.android.customization.model.color.ColorOptionImpl.PreviewInfo(
                preview(false),
                preview(true),
            ),
        type = com.android.customization.picker.color.shared.model.ColorType.PRESET_COLOR,
    )
}

private object ColorStoreKeys {
    const val PALETTE = ColorComboStore.PALETTE
    const val ACCENT = ColorComboStore.ACCENT
    const val SEED_SECONDARY = ColorComboStore.SEED_SECONDARY
    const val SEED_TERTIARY = ColorComboStore.SEED_TERTIARY
}
