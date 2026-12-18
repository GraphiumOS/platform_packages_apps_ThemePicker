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
import android.content.theming.ThemeStyle
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.customization.model.color.ColorProviderUtil
import com.android.customization.picker.color.ui.compose.BrushSlider
import com.android.systemui.monet.ColorScheme
import com.android.themepicker.R
import com.google.ux.material.libmonet.dynamiccolor.MaterialDynamicColors

/**
 * Picks three colors on one screen, with a preview of the status bar, the lock screen, the home
 * screen and Settings that follows the sliders. A combo can be saved, and applied at once.
 */
class CustomColorComboActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(
                colorScheme =
                    if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    ColorComboScreen(onClose = { finish() })
                }
            }
        }
    }
}

/** What the previews draw with, from the three colors. */
private class PreviewColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceContainer: Color,
)

private fun previewColors(combo: ColorCombo, dark: Boolean): PreviewColors {
    fun seed(hue: Float) = ColorProviderUtil.hueToColorInt(hue.toDouble())
    val scheme =
        ColorScheme(
                seed(combo.first),
                dark,
                ThemeStyle.TONAL_SPOT,
                0.0,
                seed(combo.second),
                seed(combo.third),
            )
            .materialScheme
    val colors = MaterialDynamicColors()
    fun c(color: com.google.ux.material.libmonet.dynamiccolor.DynamicColor) =
        Color(color.getArgb(scheme))
    return PreviewColors(
        primary = c(colors.primary()),
        onPrimary = c(colors.onPrimary()),
        primaryContainer = c(colors.primaryContainer()),
        onPrimaryContainer = c(colors.onPrimaryContainer()),
        secondary = c(colors.secondary()),
        secondaryContainer = c(colors.secondaryContainer()),
        onSecondaryContainer = c(colors.onSecondaryContainer()),
        tertiary = c(colors.tertiary()),
        tertiaryContainer = c(colors.tertiaryContainer()),
        onTertiaryContainer = c(colors.onTertiaryContainer()),
        surface = c(colors.surface()),
        onSurface = c(colors.onSurface()),
        onSurfaceVariant = c(colors.onSurfaceVariant()),
        surfaceContainer = c(colors.surfaceContainer()),
    )
}

@Composable
private fun ColorComboScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ColorComboStore(context) }
    var combo by remember { mutableStateOf(store.current()) }
    val saved = remember { mutableStateListOf<ColorCombo>().apply { addAll(store.saved()) } }
    val dark = isSystemInDarkTheme()
    val colors = remember(combo, dark) { previewColors(combo, dark) }

    Column(
        modifier =
            Modifier.fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.color_combo_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        // The live preview of the four places
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PreviewFrame(R.string.color_combo_preview_status_bar, Modifier.weight(1f)) {
                StatusBarPreview(colors)
            }
            PreviewFrame(R.string.color_combo_preview_lock, Modifier.weight(1f)) {
                LockPreview(colors)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PreviewFrame(R.string.color_combo_preview_home, Modifier.weight(1f)) {
                HomePreview(colors)
            }
            PreviewFrame(R.string.color_combo_preview_settings, Modifier.weight(1f)) {
                SettingsPreview(colors)
            }
        }

        // The three colors, in the same screen
        listOf(
                R.string.color_combo_first,
                R.string.color_combo_second,
                R.string.color_combo_third,
            )
            .forEachIndexed { index, title ->
                HueRow(
                    title = stringResource(title),
                    hue = combo.hues[index],
                    onHueChange = { combo = combo.withHue(index, it) },
                )
            }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { combo = ColorCombo.generate() },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                ButtonLabel(stringResource(R.string.color_combo_generate))
            }
            OutlinedButton(
                onClick = {
                    saved.clear()
                    saved.addAll(store.save(combo))
                    toast(context, R.string.color_combo_saved_toast)
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                ButtonLabel(stringResource(R.string.color_combo_save))
            }
            Button(
                onClick = {
                    if (store.apply(combo)) toast(context, R.string.color_combo_applied_toast)
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                ButtonLabel(stringResource(R.string.color_combo_apply))
            }
        }

        if (saved.isNotEmpty()) {
            Text(
                stringResource(R.string.color_combo_saved),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(saved.toList()) { item ->
                    SavedCombo(
                        item,
                        selected = item == combo,
                        onClick = { combo = item },
                        onDelete = {
                            saved.clear()
                            saved.addAll(store.delete(item))
                        },
                    )
                }
            }
        }
    }
}

/** One line, so that the three buttons keep the same width side by side. */
@Composable
private fun ButtonLabel(text: String) {
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        fontSize = 14.sp,
    )
}

private fun toast(context: Context, text: Int) =
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@Composable
private fun HueRow(title: String, hue: Float, onHueChange: (Float) -> Unit) {
    val hueColors = remember {
        (0..360 step 30).map { Color(ColorProviderUtil.hueToColorInt(it.toDouble())) }
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(20.dp)
                    .clip(CircleShape)
                    .background(Color(ColorProviderUtil.hueToColorInt(hue.toDouble())))
            )
            Text(
                title,
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        BrushSlider(
            brush = Brush.horizontalGradient(hueColors),
            sliderPosition = hue,
            valueRange = 0f..360f,
            onValueChange = onHueChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SavedCombo(
    combo: ColorCombo,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier.clip(RoundedCornerShape(16.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer
                )
                .clickable(onClick = onClick)
                .padding(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            combo.hues.forEach {
                Box(
                    Modifier.size(28.dp)
                        .clip(CircleShape)
                        .background(Color(ColorProviderUtil.hueToColorInt(it.toDouble())))
                )
            }
        }
        Text(
            "×",
            modifier =
                Modifier.clickable(onClick = onDelete).padding(horizontal = 12.dp, vertical = 2.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewFrame(title: Int, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp),
        )
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp))) { content() }
    }
}

@Composable
private fun StatusBarPreview(c: PreviewColors) {
    Column(Modifier.fillMaxSize().background(c.surface)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("9:41", color = c.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { Box(Modifier.size(7.dp).clip(CircleShape).background(c.onSurface)) }
            }
        }
        Row(
            Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Tile(c.primary, c.onPrimary, Modifier.weight(1f))
            Tile(c.secondaryContainer, c.onSecondaryContainer, Modifier.weight(1f))
            Tile(c.tertiaryContainer, c.onTertiaryContainer, Modifier.weight(1f))
        }
        Row(
            Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Tile(c.surfaceContainer, c.onSurface, Modifier.weight(1f))
            Tile(c.primaryContainer, c.onPrimaryContainer, Modifier.weight(1f))
            Tile(c.surfaceContainer, c.onSurface, Modifier.weight(1f))
        }
        Box(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(c.surfaceContainer)
        ) {
            Box(Modifier.fillMaxWidth(.6f).height(14.dp).background(c.secondary))
        }
    }
}

@Composable
private fun Tile(background: Color, content: Color, modifier: Modifier) {
    Box(
        modifier.height(34.dp).clip(RoundedCornerShape(14.dp)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(content))
    }
}

@Composable
private fun LockPreview(c: PreviewColors) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.primaryContainer, c.tertiaryContainer)))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("12:30", color = c.onPrimaryContainer, fontSize = 34.sp, fontWeight = FontWeight.Light)
            Text("Fri, Dec 18", color = c.onPrimaryContainer, fontSize = 10.sp)
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(c.secondaryContainer))
            Box(Modifier.size(26.dp).clip(CircleShape).background(c.secondaryContainer))
        }
    }
}

@Composable
private fun HomePreview(c: PreviewColors) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.tertiaryContainer, c.primaryContainer)))
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.surface)
            )
            repeat(2) {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    listOf(c.primary, c.secondary, c.tertiary, c.secondary).forEach {
                        Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(it))
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter)
                .padding(8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface)
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            listOf(c.primary, c.tertiary, c.secondary).forEach {
                Box(Modifier.size(22.dp).clip(RoundedCornerShape(8.dp)).background(it))
            }
        }
    }
}

@Composable
private fun SettingsPreview(c: PreviewColors) {
    Column(Modifier.fillMaxSize().background(c.surface).padding(10.dp)) {
        Text("Settings", color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Box(
            Modifier.padding(vertical = 6.dp)
                .fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.surfaceContainer)
        )
        listOf(
                Triple(c.primaryContainer, c.onPrimaryContainer, "Network"),
                Triple(c.secondaryContainer, c.onSecondaryContainer, "Display"),
                Triple(c.tertiaryContainer, c.onTertiaryContainer, "Sound"),
            )
            .forEach { (bg, fg, label) ->
                Row(
                    Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
                    }
                    Text(label, color = c.onSurface, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        Box(
            Modifier.padding(top = 6.dp)
                .size(width = 30.dp, height = 16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.primary)
        )
    }
}
