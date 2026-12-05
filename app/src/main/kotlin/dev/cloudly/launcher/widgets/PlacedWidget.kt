package dev.cloudly.launcher.widgets

import androidx.compose.runtime.Immutable

@Immutable
data class PlacedWidget(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val layoutMode: String,
    val page: Int = 0,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val heightDp: Int = 160,
)
