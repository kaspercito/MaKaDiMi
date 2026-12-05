package com.kaspercito.makadimi.ui.screen.home.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kaspercito.makadimi.viewModel.WrappedYear
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WrappedMilestonesCard(wrapped: WrappedYear, modifier: Modifier = Modifier) {
    val stats = wrapped.stats
    val metrics = listOf(
        stats.distinctTracks to Res.string.wrapped_milestone_tracks,
        stats.distinctArtists to Res.string.wrapped_milestone_artists,
        stats.activeDays to Res.string.wrapped_milestone_days,
    ).filter { it.first > 0 }
    Column(
        modifier.background(Brush.linearGradient(listOf(Color(0xFF25115A), Color(0xFF112C3D))))
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.CenterVertically),
    ) {
        Text(stringResource(Res.string.wrapped_milestones_title), color = Color.White, style = MaterialTheme.typography.headlineLarge)
        metrics.forEach { (value, label) ->
            Column(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)).padding(14.dp),
            ) {
                Text(formatCount(value), color = Color(0xFFDDFC86), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(label), color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
