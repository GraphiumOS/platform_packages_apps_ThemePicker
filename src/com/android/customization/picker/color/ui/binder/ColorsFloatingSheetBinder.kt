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

package com.android.customization.picker.color.ui.binder

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.customization.model.ResourceConstants
import com.android.customization.model.color.ColorOption
import com.android.customization.picker.color.ui.view.ColorOptionIconView
import com.android.customization.picker.combo.ColorComboStore
import com.android.customization.picker.combo.ComboSwatchView
import com.android.customization.picker.combo.toColorOption
import com.android.customization.picker.color.ui.viewmodel.ColorPickerViewModel
import com.android.customization.picker.color.ui.viewmodel.ColorOptionIconViewModel
import com.android.customization.picker.mode.ui.binder.DarkModeBinder
import com.android.themepicker.R
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.COLORS
import com.android.wallpaper.customization.ui.viewmodel.ThemePickerCustomizationOptionsViewModel
import com.android.wallpaper.picker.customization.ui.binder.ColorUpdateBinder
import com.android.wallpaper.picker.customization.ui.view.FloatingToolbar
import com.android.wallpaper.picker.customization.ui.view.adapter.FloatingToolbarTabAdapter
import com.android.wallpaper.picker.customization.ui.viewmodel.ColorUpdateViewModel
import com.android.wallpaper.picker.option.ui.adapter.OptionItemAdapter2
import java.lang.ref.WeakReference
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

object ColorsFloatingSheetBinder {

    fun bind(
        view: View,
        optionsViewModel: ThemePickerCustomizationOptionsViewModel,
        colorUpdateViewModel: ColorUpdateViewModel,
        lifecycleOwner: LifecycleOwner,
    ) {
        val colorsViewModel = optionsViewModel.colorPickerViewModel2
        val darkModeViewModel = optionsViewModel.darkModeViewModel
        val isFloatingSheetActive = { optionsViewModel.selectedOption.value == COLORS }

        ColorUpdateBinder.bind(
            setColor = { color ->
                view.requireViewById<TextView>(R.id.color_type_tab_subhead).setTextColor(color)
            },
            color = colorUpdateViewModel.colorOnSurface,
            shouldAnimate = isFloatingSheetActive,
            lifecycleOwner = lifecycleOwner,
        )

        val tabs = view.requireViewById<FloatingToolbar>(R.id.floating_toolbar)
        val tabContainer =
            tabs.findViewById<ViewGroup>(com.android.wallpaper.R.id.floating_toolbar_tab_container)
        ColorUpdateBinder.bind(
            setColor = { color ->
                DrawableCompat.setTint(DrawableCompat.wrap(tabContainer.background), color)
            },
            color = colorUpdateViewModel.floatingToolbarBackground,
            shouldAnimate = isFloatingSheetActive,
            lifecycleOwner = lifecycleOwner,
        )
        val tabAdapter =
            FloatingToolbarTabAdapter(
                    colorUpdateViewModel = WeakReference(colorUpdateViewModel),
                    shouldAnimateColor = isFloatingSheetActive,
                )
                .also { tabs.setAdapter(it) }

        val floatingSheetContainer =
            view.requireViewById<ViewGroup>(R.id.floating_sheet_content_container)
        ColorUpdateBinder.bind(
            setColor = { color ->
                DrawableCompat.setTint(
                    DrawableCompat.wrap(floatingSheetContainer.background),
                    color,
                )
            },
            color = colorUpdateViewModel.colorSurfaceBright,
            shouldAnimate = isFloatingSheetActive,
            lifecycleOwner = lifecycleOwner,
        )

        val subhead = view.requireViewById<TextView>(R.id.color_type_tab_subhead)
        var customTabNow = false
        var renderCombos: (() -> Unit)? = null

        bindSavedCombos(view, colorsViewModel, lifecycleOwner, { customTabNow }) { renderCombos = it }

        view.findViewById<TextView>(R.id.color_combo_button)?.setOnClickListener {
            it.context.startActivity(
                android.content.Intent(
                    it.context,
                    com.android.customization.picker.combo.CustomColorComboActivity::class.java,
                )
            )
        }

        val colorsAdapter =
            createOptionItemAdapter(
                colorUpdateViewModel = colorUpdateViewModel,
                shouldAnimateColor = isFloatingSheetActive,
                lifecycleOwner = lifecycleOwner,
            )
        val colorsList =
            view.requireViewById<RecyclerView>(R.id.colors_horizontal_list).apply {
                adapter = colorsAdapter
                layoutManager =
                    LinearLayoutManager(
                        view.context.applicationContext,
                        LinearLayoutManager.HORIZONTAL,
                        false,
                    )
            }

        DarkModeBinder.bind(
            darkModeToggle = view.findViewById(R.id.dark_mode_toggle),
            viewModel = darkModeViewModel,
            colorUpdateViewModel = colorUpdateViewModel,
            shouldAnimateColor = isFloatingSheetActive,
            lifecycleOwner = lifecycleOwner,
        )

        var customTab = false
        var lastColors: List<com.android.wallpaper.picker.option.ui.viewmodel.OptionItemViewModel2<ColorOptionIconViewModel>> = emptyList()
        fun showColors(
            all: List<com.android.wallpaper.picker.option.ui.viewmodel.OptionItemViewModel2<ColorOptionIconViewModel>>
        ) {
            // The wallpaper's colours as the original editor offers them; on the custom colour tab
            // the line of the custom colour and the saved ones is shown instead
            val shown = if (customTab) emptyList() else all
            colorsAdapter.setItems(shown) {
                var indexToFocus = shown.indexOfFirst { it.isSelected.value }
                indexToFocus = if (indexToFocus < 0) 0 else indexToFocus
                (colorsList.layoutManager as LinearLayoutManager)
                    .scrollToPositionWithOffset(indexToFocus, 0)
            }
        }

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { colorsViewModel.colorTypeTabs.collect { tabAdapter.submitList(it) } }

                // Wallpaper colours: three combinations and the dark theme button. Custom colour:
                // the colours to choose from, the three-colour screen and the saved combinations.
                launch {
                    colorsViewModel.isCustomColorTab.collect { custom ->
                        customTab = custom
                        customTabNow = custom
                        view.requireViewById<View>(R.id.dark_mode_toggle).visibility =
                            if (custom) View.GONE else View.VISIBLE
                        view.requireViewById<View>(R.id.color_combo_button).visibility = View.GONE
                        view.requireViewById<View>(R.id.colors_horizontal_list).visibility =
                            if (custom) View.GONE else View.VISIBLE
                        subhead.visibility = View.GONE
                        renderCombos?.invoke()
                        showColors(lastColors)
                    }
                }

                launch { colorsViewModel.colorTypeTabSubheader.collect { subhead.text = it } }

                launch {
                    colorsViewModel.colorOptions.collect { colorOptions ->
                        lastColors = colorOptions
                        showColors(colorOptions)
                    }
                }

                launch {
                    colorsViewModel.overridingColorOptionIndex.collect { indexToFocus ->
                        colorsList.post {
                            val layoutManager =
                                colorsList.layoutManager as? LinearLayoutManager ?: return@post
                            val itemView = layoutManager.findViewByPosition(indexToFocus)

                            if (itemView != null) {
                                val parentCenter = colorsList.width / 2
                                val itemCenter = itemView.left + itemView.width / 2
                                val scrollBy = itemCenter - parentCenter
                                colorsList.smoothScrollBy(scrollBy, 0)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Shows the combos saved on the three color screen. They behave like the colors that come from
     * the wallpaper: a tap previews one and shows it as selected (and the other colors as not),
     * and Apply sets it.
     */
    private fun bindSavedCombos(
        view: View,
        colorsViewModel: ColorPickerViewModel,
        lifecycleOwner: LifecycleOwner,
        isCustomTab: () -> Boolean,
        registerRender: (() -> Unit) -> Unit,
    ) {
        val row = view.findViewById<android.widget.LinearLayout>(R.id.saved_combos_row) ?: return
        val scroll = view.requireViewById<View>(R.id.saved_combos_scroll)
        val title = view.requireViewById<View>(R.id.saved_combos_title)
        val context = view.context
        val store = ColorComboStore(context.applicationContext)
        val size = (44 * context.resources.displayMetrics.density).toInt()
        val gap = (10 * context.resources.displayMetrics.density).toInt()
        val options = mutableListOf<Pair<ComboSwatchView, ColorOption>>()

        /** Marks the combo that is previewed, or else the one that is applied. */
        fun updateSelection(previewing: ColorOption?) {
            val applied = store.appliedHexes()
            options.forEach { (swatch, option) ->
                val comboHexes = option.packagesByCategory.let {
                    listOf(
                        it[ResourceConstants.OVERLAY_CATEGORY_SYSTEM_PALETTE],
                        it[ResourceConstants.OVERLAY_SEED_SECONDARY],
                        it[ResourceConstants.OVERLAY_SEED_TERTIARY],
                    )
                }
                swatch.isCurrent =
                    if (previewing != null) previewing.isEquivalent(option)
                    else applied != null && applied == comboHexes
            }
        }

        fun render() {
            row.removeAllViews()
            options.clear()
            val combos = store.saved()
            // The first of the line is the custom colour: a round button with a palette icon, as high
            // as the swatches and in the middle of them, that opens the three-colour screen
            if (isCustomTab()) {
                val custom = android.widget.ImageView(context).apply {
                    setImageResource(R.drawable.ic_palette_filled_24px)
                    scaleType = android.widget.ImageView.ScaleType.CENTER
                    setColorFilter(context.getColor(R.color.materialColorOnSurface))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.OVAL
                        setColor(
                            android.graphics.Color.argb(
                                50,
                                android.graphics.Color.red(context.getColor(R.color.materialColorOnSurface)),
                                android.graphics.Color.green(context.getColor(R.color.materialColorOnSurface)),
                                android.graphics.Color.blue(context.getColor(R.color.materialColorOnSurface)),
                            )
                        )
                    }
                    contentDescription = context.getString(R.string.color_combo_button)
                    setOnClickListener {
                        it.context.startActivity(
                            android.content.Intent(
                                it.context,
                                com.android.customization.picker.combo.CustomColorComboActivity::class.java,
                            )
                        )
                    }
                }
                row.addView(
                    custom,
                    android.widget.LinearLayout.LayoutParams(size, size).apply {
                        marginEnd = gap
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    },
                )
            }
            combos.forEach { combo ->
                val option = combo.toColorOption()
                val swatch = ComboSwatchView(context, combo)
                swatch.setOnClickListener {
                    if (!swatch.isCurrent) colorsViewModel.previewColorOption(option)
                }
                options += swatch to option
                row.addView(
                    swatch,
                    android.widget.LinearLayout.LayoutParams(size, size).apply {
                        marginEnd = gap
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    },
                )
            }
            scroll.visibility = if (isCustomTab()) View.VISIBLE else View.GONE
            title.visibility = View.GONE
        }

        registerRender { render() }
        // Saving happens on the other screen, so look again whenever this one is shown
        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                render()
                // The same two things that the other colors follow
                combine(colorsViewModel.overridingColorOption, colorsViewModel.selectedColorOption) {
                        overriding,
                        _ ->
                        overriding
                    }
                    .collect { updateSelection(it) }
            }
        }
    }

    private fun createOptionItemAdapter(
        colorUpdateViewModel: ColorUpdateViewModel,
        shouldAnimateColor: () -> Boolean,
        lifecycleOwner: LifecycleOwner,
    ): OptionItemAdapter2<ColorOptionIconViewModel> =
        OptionItemAdapter2(
            layoutResourceId = R.layout.color_option,
            lifecycleOwner = lifecycleOwner,
            bindPayload = { itemView: View, colorIcon: ColorOptionIconViewModel ->
                val colorOptionIconView =
                    itemView.requireViewById<ColorOptionIconView>(
                        com.android.wallpaper.R.id.background
                    )
                val binding =
                    ColorOptionIconBinder.bind(
                        view = colorOptionIconView,
                        viewModel = colorIcon,
                        colorUpdateViewModel = colorUpdateViewModel,
                        shouldAnimateColor = shouldAnimateColor,
                        lifecycleOwner = lifecycleOwner,
                    )
                return@OptionItemAdapter2 DisposableHandle { binding.destroy() }
            },
            colorUpdateViewModel = WeakReference(colorUpdateViewModel),
            shouldAnimateColor = shouldAnimateColor,
        )
}
