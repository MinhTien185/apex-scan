package com.apexscan.pdf.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

enum class NavIconKind { FILES, TOOLS, SETTINGS }

/**
 * Bottom-nav animated icon powered by ApexIcons, preserving the existing NavIconKind signature.
 */
@Composable
fun AnimatedNavIcon(
    kind: NavIconKind,
    selected: Boolean,
    pressed: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val iconId = when (kind) {
        NavIconKind.FILES -> ApexIconId.FILES
        NavIconKind.TOOLS -> ApexIconId.GRID
        NavIconKind.SETTINGS -> ApexIconId.SETTINGS
    }
    ApexIcon(
        id = iconId,
        contentDescription = contentDescription,
        modifier = modifier,
        tile = false,
        tint = tint,
        animate = selected || pressed
    )
}
