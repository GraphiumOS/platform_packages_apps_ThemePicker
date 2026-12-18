/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.customization.picker.color.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation.Horizontal
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.compose.animation.bounceable
import com.android.compose.theme.PlatformTheme
import com.android.customization.model.color.ColorOption
import com.android.customization.picker.color.shared.model.ColorType
import com.android.customization.picker.color.ui.viewmodel.ColorOptionIconViewModel
import com.android.customization.picker.color.ui.viewmodel.ColorOptionViewModel
import com.android.customization.picker.color.ui.viewmodel.ColorPickerViewModel
import com.android.customization.picker.mode.ui.viewmodel.DarkModeViewModel
import com.android.systemui.monet.ColorScheme
import com.android.themepicker.R
import com.android.wallpaper.config.BaseFlags
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun ColorFloatingSheet(
    darkModeViewModel: DarkModeViewModel,
    colorPickerViewModel: ColorPickerViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedColorOption by
        colorPickerViewModel.selectedColorOption.collectAsStateWithLifecycle(initialValue = null)
    val overridingColorOption by
        colorPickerViewModel.overridingColorOption.collectAsStateWithLifecycle()
    val selectedStyle by
        colorPickerViewModel.selectedStyle.collectAsStateWithLifecycle(initialValue = null)
    val overridingStyle by
        colorPickerViewModel.overridingStyle.collectAsStateWithLifecycle(initialValue = null)
    val selectedHue by colorPickerViewModel.selectedHue.collectAsStateWithLifecycle()
    val overridingHue by
        colorPickerViewModel.overridingHue.collectAsStateWithLifecycle(initialValue = null)
    val currentScreen by colorPickerViewModel.currentScreen.collectAsStateWithLifecycle()
    val previewingColorOptionKey: String? by remember {
        derivedStateOf {
            colorPickerViewModel.getPreviewingColorOptionKey(
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }
    val previewingStyle: Int? by remember {
        derivedStateOf {
            colorPickerViewModel.getPreviewingStyle(
                selectedStyle = selectedStyle,
                overridingStyle = overridingStyle,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }
    val hueSliderPosition: Float by remember {
        derivedStateOf {
            colorPickerViewModel.getHueSliderPosition(
                selectedHue = selectedHue,
                overridingHue = overridingHue,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }
    val previewingColorOption: ColorOption? by remember {
        derivedStateOf {
            colorPickerViewModel.getCurrentScreenPreviewingColorOption(
                currentScreen = currentScreen,
                selectedHue = selectedHue,
                overridingHue = overridingHue,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }

    val previewingIsDarkMode: Boolean by
        darkModeViewModel.previewingIsDarkMode.collectAsStateWithLifecycle(initialValue = false)
    val screen: ColorPickerViewModel.Screen by
        colorPickerViewModel.currentScreen.collectAsStateWithLifecycle()
    val toggleIsDarkMode: () -> Unit by
        darkModeViewModel.toggleDarkMode.collectAsStateWithLifecycle(initialValue = {})
    val isDarkModeToggleEnabled: Boolean by
        darkModeViewModel.isEnabled.collectAsStateWithLifecycle(initialValue = false)

    val colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>> by
        colorPickerViewModel.colorSeedOptions.collectAsStateWithLifecycle(
            initialValue = emptyList()
        )
    val styleOptions = colorPickerViewModel.styleOptions.map { StyleBounceable(it) }

    // Wallpaper colors and all other colors are shown in separate rows on handheld devices
    val (wallpaperSeedOptions, otherSeedOptions) =
        remember(colorSeedOptions) { splitColorSeedOptions(colorSeedOptions) }
    // Keep color seed list states at top level to persist scroll state across variant & freeform
    // picker
    val lazyListState: LazyListState = rememberLazyListState()
    val otherLazyListState: LazyListState = rememberLazyListState()

    LaunchedEffect(colorSeedOptions) {
        val selectedOptionKey = colorPickerViewModel.selectedColorOptionKey.first()
        // The desktop layout has a single row, with one item for each non empty color type
        if (BaseFlags.get(context).shouldShowDesktopUi(context)) {
            val groupIdx =
                colorSeedOptions
                    .filter { it.second.isNotEmpty() }
                    .indexOfFirst { group -> group.second.any { it.key == selectedOptionKey } }
            if (groupIdx != -1) {
                lazyListState.animateScrollToItem(groupIdx)
            }
        } else {
            val wallpaperIdx = getLazyListIndex(wallpaperSeedOptions, selectedOptionKey)
            if (wallpaperIdx != -1) {
                lazyListState.animateScrollToItem(wallpaperIdx)
            }
            val otherIdx = getLazyListIndex(otherSeedOptions, selectedOptionKey)
            if (otherIdx != -1) {
                otherLazyListState.animateScrollToItem(otherIdx)
            }
        }
    }

    PlatformTheme {
        val scheme =
            if (colorPickerViewModel.isUiColorPreviewEnabled(LocalContext.current)) {
                val previewScheme =
                    remember(previewingColorOption, previewingIsDarkMode, previewingStyle) {
                        previewingColorOption?.let {
                            ColorScheme(
                                    it.seedColors,
                                    previewingIsDarkMode,
                                    previewingStyle ?: it.style,
                                )
                                .materialScheme
                        }
                    }
                previewScheme?.let { getColorScheme(previewScheme) } ?: MaterialTheme.colorScheme
            } else MaterialTheme.colorScheme

        ColorPreviewTheme(scheme) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
            ) { value ->
                when (value) {
                    ColorPickerViewModel.Screen.LANDING ->
                        ColorFloatingSheetLanding(
                            isDarkMode = previewingIsDarkMode,
                            toggleIsDarkMode = toggleIsDarkMode,
                            isDarkModeToggleEnabled = isDarkModeToggleEnabled,
                            isUiColorPreviewEnabled =
                                colorPickerViewModel.isUiColorPreviewEnabled(LocalContext.current),
                            colorSeedOptions = colorSeedOptions,
                            selectedColorSeedKey = previewingColorOptionKey,
                            lazyListState = lazyListState,
                            otherLazyListState = otherLazyListState,
                            navigateToVariantPicker = colorPickerViewModel::navigateToVariantPicker,
                            navigateToFreeformPicker =
                                colorPickerViewModel::navigateToFreeformPicker,
                            modifier = modifier,
                        )
                    ColorPickerViewModel.Screen.VARIANT_PICKER ->
                        ColorVariantPicker(
                            styleOptions = styleOptions,
                            selectedOption = previewingStyle,
                            previewingSeedColors = previewingColorOption?.seedColors,
                            previewingIsDarkMode = previewingIsDarkMode,
                            onClick = colorPickerViewModel::onStyleOptionClick,
                            onCancel = colorPickerViewModel::cancelStyleOptionSelection,
                            onConfirm = colorPickerViewModel::confirmStyleOptionSelection,
                            navigateToLanding = colorPickerViewModel::navigateToLanding,
                            modifier = modifier,
                        )
                    ColorPickerViewModel.Screen.FREEFORM_PICKER ->
                        FreeformColorPicker(
                            hueSliderPosition = hueSliderPosition,
                            onHueChange = colorPickerViewModel::updateHue,
                            onCancel = colorPickerViewModel::cancelFreeformColor,
                            onConfirm = colorPickerViewModel::confirmFreeformColor,
                            navigateToLanding = colorPickerViewModel::navigateToLanding,
                            modifier = modifier,
                        )
                }
            }
        }
    }
}

@Composable
fun ColorFloatingSheetLanding(
    isDarkMode: Boolean,
    toggleIsDarkMode: () -> Unit,
    isDarkModeToggleEnabled: Boolean,
    isUiColorPreviewEnabled: Boolean,
    colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>>,
    selectedColorSeedKey: String?,
    lazyListState: LazyListState,
    navigateToVariantPicker: () -> Unit,
    navigateToFreeformPicker: () -> Unit,
    modifier: Modifier,
    otherLazyListState: LazyListState = rememberLazyListState(),
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    val context = LocalContext.current
    val isDesktopUi = remember(context) { BaseFlags.get(context).shouldShowDesktopUi(context) }
    val isFocusRingsEnabled = remember(context) { BaseFlags.get(context).isFocusRingsEnabled() }
    val (wallpaperSeedOptions, otherSeedOptions) =
        remember(colorSeedOptions) { splitColorSeedOptions(colorSeedOptions) }
    // The first row holds the wallpaper colors, or the other colors if there are none
    val firstRowOptions = wallpaperSeedOptions.ifEmpty { otherSeedOptions }
    val secondRowOptions =
        if (wallpaperSeedOptions.isEmpty()) emptyList() else otherSeedOptions

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(shape = RoundedCornerShape(28.dp))
                .drawBehind { drawRect(colorScheme.surfaceBright) }
    ) {
        Column(modifier = Modifier.padding(top = 16.dp, bottom = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement =
                    if (isDesktopUi) Arrangement.End else Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isDesktopUi) {
                    Text(
                        text =
                            stringResource(
                                getColorTypeTitle(
                                    firstRowOptions.firstOrNull()?.first
                                        ?: ColorType.WALLPAPER_COLOR
                                )
                            ),
                        color = colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                val paletteIndication =
                    if (isFocusRingsEnabled) {
                        ripple(focusRingShape = CircleShape)
                    } else {
                        LocalIndication.current
                    }
                Box(
                    modifier =
                        Modifier.size(32.dp)
                            .background(color = colorScheme.surfaceDim, shape = CircleShape)
                            .clip(CircleShape)
                            .clickable(
                                onClick = {
                                    // Three colors, live preview, saved combos
                                    context.startActivity(
                                        android.content.Intent(
                                            context,
                                            com.android.customization.picker.combo
                                                .CustomColorComboActivity::class
                                                .java,
                                        )
                                    )
                                },
                                interactionSource = remember { MutableInteractionSource() },
                                indication = paletteIndication,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        painter =
                            painterResource(
                                com.android.wallpaper.R.drawable.ic_palette_filled_24px
                            ),
                        contentDescription = stringResource(R.string.freeform_color_picker_button),
                        tint = colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val uiDarkMode =
                if (isUiColorPreviewEnabled) {
                    isDarkMode
                } else {
                    LocalConfiguration.current.isNightModeActive
                }
            if (isDesktopUi) {
                DesktopColorSeedRow(
                    colorSeedOptions = colorSeedOptions,
                    selectedColorSeedKey = selectedColorSeedKey,
                    lazyListState = lazyListState,
                    uiDarkMode = uiDarkMode,
                    navigateToVariantPicker = navigateToVariantPicker,
                )
            } else {
                ColorSeedRow(
                    colorSeedOptions = firstRowOptions,
                    selectedColorSeedKey = selectedColorSeedKey,
                    lazyListState = lazyListState,
                    uiDarkMode = uiDarkMode,
                    navigateToVariantPicker = navigateToVariantPicker,
                    testTag = "com.google.android.apps.wallpaper:id/colors_horizontal_list",
                )
                if (secondRowOptions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text =
                            stringResource(getColorTypeTitle(secondRowOptions.first().first)),
                        color = colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorSeedRow(
                        colorSeedOptions = secondRowOptions,
                        selectedColorSeedKey = selectedColorSeedKey,
                        lazyListState = otherLazyListState,
                        uiDarkMode = uiDarkMode,
                        navigateToVariantPicker = navigateToVariantPicker,
                        testTag =
                            "com.google.android.apps.wallpaper:id/other_colors_horizontal_list",
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val darkThemeRowShape = RoundedCornerShape(16.dp)
            val darkThemeRowIndication =
                ripple(focusRingShape = darkThemeRowShape, enablePressIndication = false).takeIf {
                    isFocusRingsEnabled
                }
            Row(
                modifier =
                    Modifier.padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .clip(darkThemeRowShape)
                        .toggleable(
                            value = isDarkMode,
                            enabled = isDarkModeToggleEnabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = darkThemeRowIndication,
                            onValueChange = { toggleIsDarkMode() },
                        )
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.mode_title),
                    color = colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )

                Switch(
                    checked = isDarkMode,
                    onCheckedChange = null,
                    enabled = isDarkModeToggleEnabled,
                    thumbContent =
                        if (isDarkMode) {
                            {
                                Icon(
                                    painter =
                                        painterResource(
                                            com.android.wallpaper.R.drawable.ic_check_wallpaper
                                        ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = colorScheme.onPrimary,
                            checkedTrackColor = colorScheme.primary,
                            checkedBorderColor = Color.Transparent,
                            checkedIconColor = colorScheme.primary,
                            uncheckedThumbColor = colorScheme.outline,
                            uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                            uncheckedBorderColor = colorScheme.outline,
                            uncheckedIconColor = colorScheme.surfaceContainerHighest,
                            disabledCheckedThumbColor = colorScheme.surface,
                            disabledCheckedTrackColor =
                                colorScheme.onSurface
                                    .copy(alpha = 0.12f)
                                    .compositeOver(colorScheme.surface),
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledCheckedIconColor =
                                colorScheme.onSurface
                                    .copy(alpha = 0.38f)
                                    .compositeOver(colorScheme.surface),
                        ),
                )
            }
        }
    }
}

@Composable
fun OptionListGroupDivider(modifier: Modifier = Modifier) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Box(
        modifier =
            modifier
                .width(12.dp)
                .height(28.dp)
                .padding(horizontal = 5.dp)
                .drawBehind {
                    drawRoundRect(
                        color = colorScheme.onSurfaceVariant,
                        cornerRadius = CornerRadius(x = 1.dp.toPx(), y = 1.dp.toPx()),
                    )
                }
                .semantics { hideFromAccessibility() }
    )
}

@Composable
fun ColorSeedOption(
    isDarkMode: Boolean,
    isSelected: Boolean,
    colorIcon: ColorOptionIconViewModel,
    modifier: Modifier = Modifier,
) {
    ColorOption(isSelected = isSelected, modifier = modifier) {
        // Round up width and height to prevent empty sub-pixel gaps between quadrants
        // on all screen densities and during bounce animations.
        val quadrantSize = Size(ceil(size.width / 2f), ceil(size.height / 2f))
        onDrawBehind {
            drawRect(
                color =
                    if (isDarkMode) {
                        Color(colorIcon.darkThemeColor0)
                    } else {
                        Color(colorIcon.lightThemeColor0)
                    },
                size = quadrantSize,
            )
            drawRect(
                color =
                    if (isDarkMode) {
                        Color(colorIcon.darkThemeColor1)
                    } else {
                        Color(colorIcon.lightThemeColor1)
                    },
                topLeft = Offset(x = size.width / 2f, y = 0f),
                size = quadrantSize,
            )
            drawRect(
                color =
                    if (isDarkMode) {
                        Color(colorIcon.darkThemeColor2)
                    } else {
                        Color(colorIcon.lightThemeColor2)
                    },
                topLeft = Offset(x = 0f, y = size.height / 2f),
                size = quadrantSize,
            )
            drawRect(
                color =
                    if (isDarkMode) {
                        Color(colorIcon.darkThemeColor3)
                    } else {
                        Color(colorIcon.lightThemeColor3)
                    },
                topLeft = Offset(x = size.width / 2f, y = size.height / 2f),
                size = quadrantSize,
            )
        }
    }
}

@Composable
fun SelectableColorSeedOption(
    isDarkMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    colorIcon: ColorOptionIconViewModel,
    enableDrillDown: Boolean,
    navigateToVariantPicker: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    val enableVariantPicker: Boolean = isSelected && enableDrillDown
    val roundedCornerShape = RoundedCornerShape(18.dp)
    val variantPickerButtonLabel: String = stringResource(R.string.variant_color_picker_button)

    val selectedStateDescription = stringResource(R.string.selected_state_description)
    val selectionModifier =
        if (enableVariantPicker || !isSelected) {
            // Make sure click action and onClick label for Talkback are updated based on whether
            // the option is selected and has a variant picker drill down
            Modifier.selectable(
                    selected = isSelected,
                    onClick = {
                        if (enableVariantPicker) {
                            navigateToVariantPicker()
                        } else if (!isSelected) {
                            onClick()
                        }
                    },
                    interactionSource = remember { MutableInteractionSource() },
                    indication =
                        ripple(focusRingShape = roundedCornerShape, enablePressIndication = false),
                )
                .semantics {
                    this.contentDescription = contentDescription
                    if (enableVariantPicker) {
                        this.onClick(label = variantPickerButtonLabel, action = null)
                    }
                }
        } else {
            // For options that have no click action (i.e. selected options without a variant picker
            // drill down), make sure selected state is announced in talkback without click action
            Modifier.semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.stateDescription = selectedStateDescription
            }
        }
    Box(modifier = modifier) {
        ColorSeedOption(
            isDarkMode = isDarkMode,
            isSelected = isSelected,
            colorIcon = colorIcon,
            modifier = selectionModifier,
        )

        if (enableVariantPicker) {
            // Edit icon
            Box(
                modifier =
                    Modifier.size(dimensionResource(R.dimen.floating_sheet_clock_edit_icon_size))
                        .align(Alignment.TopEnd)
                        .offset(x = 15.dp, y = (-15).dp)
                        .drawBehind {
                            drawCircle(color = colorScheme.surfaceBright, radius = 18.dp.toPx())
                            drawCircle(color = colorScheme.primary, radius = 14.dp.toPx())
                        }
            ) {
                Icon(
                    modifier = Modifier.fillMaxSize(),
                    painter = painterResource(R.drawable.edit_icon_foreground),
                    tint = colorScheme.onPrimary,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun DesktopColorSeedRow(
    colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>>,
    selectedColorSeedKey: String?,
    lazyListState: LazyListState,
    uiDarkMode: Boolean,
    navigateToVariantPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    val visibleGroups =
        remember(colorSeedOptions) { colorSeedOptions.filter { it.second.isNotEmpty() } }
    val coroutineScope = rememberCoroutineScope()
    val getCurrentWidth = { lazyListState.layoutInfo.viewportSize.width.toFloat() }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        AnimatedVisibility(
            visible = lazyListState.canScrollBackward,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        lazyListState.animateScrollBy(-getCurrentWidth() * 0.8f)
                    }
                },
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceDim.copy(alpha = 0.8f),
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.padding(start = 20.dp, end = 8.dp, bottom = 9.dp).size(36.dp),
            ) {
                Icon(
                    painter = painterResource(com.android.wallpaper.R.drawable.ic_arrow_back_24px),
                    contentDescription =
                        stringResource(
                            com.android.wallpaper.R.string.previous_page_content_description
                        ),
                )
            }
        }

        LazyRow(
            state = lazyListState,
            verticalAlignment = Alignment.Top,
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier.weight(1f)
                    .drawWithContent {
                        drawContent()
                        val fadeWidth = 20.dp.toPx()
                        val surfaceBright = colorScheme.surfaceBright
                        if (lazyListState.canScrollBackward) {
                            drawRect(
                                brush =
                                    Brush.horizontalGradient(
                                        colors = listOf(surfaceBright, Color.Transparent),
                                        startX = 0f,
                                        endX = fadeWidth,
                                    ),
                                size = Size(fadeWidth, size.height),
                            )
                        }
                        if (lazyListState.canScrollForward) {
                            drawRect(
                                brush =
                                    Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, surfaceBright),
                                        startX = size.width - fadeWidth,
                                        endX = size.width,
                                    ),
                                topLeft = Offset(size.width - fadeWidth, 0f),
                                size = Size(fadeWidth, size.height),
                            )
                        }
                    }
                    .semantics { testTagsAsResourceId = true }
                    .testTag("com.google.android.apps.wallpaper:id/colors_horizontal_list"),
        ) {
            itemsIndexed(items = visibleGroups, key = { _, item -> item.first }) {
                visibleGroupIdx,
                colorTypeToOptions ->
                val colorList = colorTypeToOptions.second
                Column(modifier = Modifier.width(IntrinsicSize.Min)) {
                    Text(
                        text =
                            stringResource(
                                when (colorTypeToOptions.first) {
                                    ColorType.FREEFORM_COLOR ->
                                        R.string.freeform_color_title_desktop
                                    ColorType.WALLPAPER_COLOR ->
                                        R.string.wallpaper_color_title_2_desktop
                                    ColorType.HARDWARE_COLOR -> R.string.cmf_color_title_desktop
                                    ColorType.PRESET_COLOR -> R.string.preset_color_tab_2_desktop
                                }
                            ),
                        color = colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        colorList.forEachIndexed { idx, option ->
                            val coroutineScope: CoroutineScope = rememberCoroutineScope()
                            SelectableColorSeedOption(
                                isDarkMode = uiDarkMode,
                                isSelected = option.key == selectedColorSeedKey,
                                onClick = {
                                    option.onClick?.invoke()
                                    coroutineScope.launch { option.clickBounceAnimate() }
                                },
                                colorIcon = option.icon,
                                enableDrillDown = option.enableDrillDown,
                                navigateToVariantPicker = navigateToVariantPicker,
                                contentDescription = option.text.asComposeString(),
                                modifier =
                                    Modifier.size(
                                            dimensionResource(
                                                R.dimen.floating_sheet_color_option_size
                                            )
                                        )
                                        .bounceable(
                                            bounceable = colorList[idx],
                                            previousBounceable =
                                                if (idx > 0) colorList[idx - 1] else null,
                                            nextBounceable =
                                                if (idx < colorList.lastIndex) colorList[idx + 1]
                                                else null,
                                            orientation = Horizontal,
                                        ),
                            )
                        }
                        if (visibleGroupIdx != visibleGroups.lastIndex) {
                            OptionListGroupDivider()
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = lazyListState.canScrollForward,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        lazyListState.animateScrollBy(getCurrentWidth() * 0.8f)
                    }
                },
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceDim.copy(alpha = 0.8f),
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.padding(start = 8.dp, end = 20.dp, bottom = 9.dp).size(36.dp),
            ) {
                Icon(
                    painter =
                        painterResource(com.android.wallpaper.R.drawable.ic_arrow_forward_24px),
                    contentDescription =
                        stringResource(com.android.wallpaper.R.string.next_page_content_description),
                )
            }
        }
    }
}

@Composable
private fun ColorSeedRow(
    colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>>,
    selectedColorSeedKey: String?,
    lazyListState: LazyListState,
    uiDarkMode: Boolean,
    navigateToVariantPicker: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val optionSize = dimensionResource(R.dimen.floating_sheet_color_option_size)
    val horizontalPadding = 20.dp

    LazyRow(
        state = lazyListState,
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
            modifier
                .semantics { testTagsAsResourceId = true }
                .testTag(testTag),
    ) {
        var startIdx = 0
        colorSeedOptions.forEachIndexed { colorTypeIdx, (_, colorList) ->
            if (colorTypeIdx != 0) {
                startIdx++
                item { OptionListGroupDivider() }
            }
            val sectionStartIdx = startIdx
            startIdx += colorList.size
            itemsIndexed(colorList) { idx, option ->
                val coroutineScope: CoroutineScope = rememberCoroutineScope()
                val lazyListIdx = sectionStartIdx + idx
                SelectableColorSeedOption(
                    isDarkMode = uiDarkMode,
                    isSelected = option.key == selectedColorSeedKey,
                    onClick = {
                        option.onClick?.invoke()
                        coroutineScope.launch {
                            option.clickBounceAnimate()
                            val parentCenter = lazyListState.layoutInfo.viewportSize.width / 2
                            val itemCenter = with(density) { optionSize.toPx() / 2 }
                            val itemOffset = with(density) { horizontalPadding.toPx() }
                            val centerOffset = (itemOffset + itemCenter - parentCenter).toInt()
                            lazyListState.animateScrollToItem(lazyListIdx, centerOffset)
                        }
                    },
                    colorIcon = option.icon,
                    enableDrillDown = option.enableDrillDown,
                    navigateToVariantPicker = navigateToVariantPicker,
                    contentDescription = option.text.asComposeString(),
                    modifier =
                        Modifier.size(optionSize)
                            .bounceable(
                                bounceable = colorList[idx],
                                previousBounceable = if (idx > 0) colorList[idx - 1] else null,
                                nextBounceable =
                                    if (idx < colorList.lastIndex) colorList[idx + 1] else null,
                                orientation = Horizontal,
                            ),
                )
            }
        }
    }
}

/** Splits the non empty color groups into wallpaper colors and all other colors. */
private fun splitColorSeedOptions(
    colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>>
) =
    colorSeedOptions
        .filter { it.second.isNotEmpty() }
        .partition { it.first == ColorType.WALLPAPER_COLOR }

/** Index of the option in a [ColorSeedRow], counting the group dividers, or -1 if not found. */
private fun getLazyListIndex(
    colorSeedOptions: List<Pair<ColorType, List<ColorOptionViewModel>>>,
    key: String?,
): Int {
    var startIdx = 0
    for ((_, colorList) in colorSeedOptions) {
        val idx = colorList.indexOfFirst { it.key == key }
        if (idx != -1) return startIdx + idx
        // Add 1 to account for the divider added between color types
        startIdx += colorList.size + 1
    }
    return -1
}

private fun getColorTypeTitle(colorType: ColorType): Int =
    when (colorType) {
        ColorType.FREEFORM_COLOR -> R.string.freeform_color_title
        ColorType.WALLPAPER_COLOR -> R.string.wallpaper_color_title_2
        ColorType.HARDWARE_COLOR -> R.string.cmf_color_title
        ColorType.PRESET_COLOR -> R.string.preset_color_tab_2
    }
