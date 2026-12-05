package com.kaspercito.makadimi.ui.screen.home.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kaspercito.domain.extension.now
import com.kaspercito.makadimi.ui.navigation.destination.home.WrappedDestination
import kotlinx.coroutines.delay
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun isWrappedSeason(): Boolean {
    var date by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            date = now()
        }
    }
    return date.month == kotlinx.datetime.Month.DECEMBER
}

@Composable
internal fun WrappedSeasonCard(navController: NavController) {
    if (!isWrappedSeason()) return
    val year = now().year
    Surface(
        onClick = { navController.navigate(WrappedDestination) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF251350),
        contentColor = Color.White,
    ) {
        Box {
            Canvas(Modifier.matchParentSize()) {
                for (ring in 1..5) {
                    drawCircle(
                        color = if (ring % 2 == 0) Color(0xFFD3F55A) else Color(0xFFF2A7FF),
                        radius = size.height * ring / 6f,
                        center = Offset(size.width * 0.94f, size.height * 0.72f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
                    )
                }
            }
            Column(Modifier.fillMaxWidth(0.74f).padding(horizontal = 14.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.wrapped_year, year.toString()), style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(stringResource(Res.string.wrapped_open_stories), style = MaterialTheme.typography.labelLarge, color = Color(0xFFD3F55A))
            }
        }
    }
}
