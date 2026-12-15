package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

@Composable
internal fun Modifier.musicHeaderDivider(): Modifier {
    val stroke = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    val accent = MaterialTheme.colorScheme.primary
    return drawWithContent {
        drawContent()
        val inset = 14.dp.toPx()
        val thickness = 1.dp.toPx()
        if (size.width > inset * 2f) {
            val y = size.height - thickness / 2f
            drawLine(stroke, Offset(inset, y), Offset(size.width - inset, y), thickness)
            val start = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - inset else inset
            val end = if (start == inset) start + 32.dp.toPx() else start - 32.dp.toPx()
            drawLine(accent, Offset(start, y - thickness), Offset(end, y - thickness), thickness * 2f,
                androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MusicTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
        navigationIconContentColor = MaterialTheme.colorScheme.primary,
        actionIconContentColor = MaterialTheme.colorScheme.onBackground,
    ),
) {
    TopAppBar(
        title = {
            androidx.compose.material3.ProvideTextStyle(
                MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            ) { title() }
        },
        modifier = modifier.musicHeaderDivider(),
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        colors = colors,
    )
}
