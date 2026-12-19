package com.kaspercito.makadimi.ui.component
import com.kaspercito.domain.manager.MusicOption
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.kaspercito.domain.dj.DjVoice
import com.kaspercito.makadimi.Platform
import com.kaspercito.makadimi.getPlatform
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import makadimi.composeapp.generated.resources.*

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.dj.DjSession
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.data.dj.DjQueueBuilder
import com.kaspercito.makadimi.ui.theme.LeafShapeLarge
import com.kaspercito.makadimi.ui.theme.LeafShapeSmall
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kaspercito.makadimi.ui.theme.auroraBrush
import com.kaspercito.makadimi.ui.theme.monoFontFamily
import com.kaspercito.makadimi.ui.theme.neonGlow
import com.kaspercito.makadimi.ui.theme.LocalIsDarkTheme
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.icon.PlayArrow
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.dj_active
import makadimi.composeapp.generated.resources.dj_eyebrow_off
import makadimi.composeapp.generated.resources.dj_eyebrow_on
import makadimi.composeapp.generated.resources.dj_feature_fresh
import makadimi.composeapp.generated.resources.dj_feature_taste
import makadimi.composeapp.generated.resources.dj_feature_voice
import makadimi.composeapp.generated.resources.dj_preparing
import makadimi.composeapp.generated.resources.home_dj_description
import makadimi.composeapp.generated.resources.dj_description
import makadimi.composeapp.generated.resources.dj_need_key
import makadimi.composeapp.generated.resources.dj_no_songs
import makadimi.composeapp.generated.resources.dj_start
import makadimi.composeapp.generated.resources.dj_stop
import makadimi.composeapp.generated.resources.dj_title
import makadimi.composeapp.generated.resources.pulse_mix
import makadimi.composeapp.generated.resources.pulse_empty
import makadimi.composeapp.generated.resources.pulse_error
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * El orbe del DJ: un círculo con degradado aurora que "respira" y emite ondas mientras el DJ está
 * activo. Se reutiliza en la tarjeta de Inicio, en la hoja del DJ y en el dock de escritorio.
 */
@Composable
fun DjOrb(
    active: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    // Cuánto espacio extra se reserva alrededor para las ondas: 1.5 es el original (Inicio y hoja);
    // el dock usa menos para no estirar la barra.
    halo: Float = 1.5f,
    animate: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    // El orbe vive en la barra inferior, visible en TODAS las pantallas: si respirara siempre, la app
    // redibujaría un brillo a 60 fps de forma permanente (y el celular se calienta). Quieto cuando el
    // DJ está apagado; solo se anima mientras está en el aire.
    val animateOrb = active && animate
    val transition = if (animateOrb) rememberInfiniteTransition(label = "djOrb") else null
    val idle = remember { mutableStateOf(1f) }
    val breathe by if (transition != null) {
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "djBreathe",
        )
    } else {
        idle
    }
    val wave by if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
            label = "djWave",
        )
    } else {
        idle
    }
    Box(modifier = modifier.size(size * halo), contentAlignment = Alignment.Center) {
        if (animateOrb) {
            // Dos ondas desfasadas que se expanden y se desvanecen.
            listOf(0f, 0.5f).forEach { phase ->
                Box(
                    Modifier
                        .size(size)
                        .graphicsLayer {
                            val p = (wave + phase) % 1f
                            scaleX = 1f + p * 0.5f
                            scaleY = 1f + p * 0.5f
                            alpha = (1f - p) * 0.45f
                        }.background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }
                .neonGlow(MaterialTheme.colorScheme.primary.copy(alpha = if (active) 0.7f else 0.4f), size / 3)
                .clip(CircleShape)
                .background(auroraBrush())
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "DJ",
                color = Color.White,
                fontFamily = monoFontFamily(),
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.36f).sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Barras de ecualizador: bailan mientras el DJ está en el aire y se quedan quietas y bajas si no. */
@Composable
private fun DjEqualizer(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "djEq")
    val periods = remember { listOf(620, 810, 540, 730, 900, 660) }
    val still = remember { mutableStateOf(0.2f) }
    // Si no está en el aire no se crea ninguna animación: las barras se quedan quietas y bajas.
    val bars =
        periods.mapIndexed { i, ms ->
            if (active) {
                transition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec =
                        infiniteRepeatable(
                            tween(ms, easing = FastOutSlowInEasing),
                            RepeatMode.Reverse,
                            initialStartOffset = androidx.compose.animation.core.StartOffset(i * 90),
                        ),
                    label = "djEqBar$i",
                )
            } else {
                still
            }
        }
    Row(
        modifier = modifier.height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        // Se escala en la capa gráfica: no relayout por cuadro.
                        scaleY = if (active) bar.value else 0.2f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }.clip(RoundedCornerShape(2.dp))
                    .background(color.copy(alpha = if (active) 0.95f else 0.45f)),
            )
        }
    }
}

/** Etiqueta pequeña tipo HUD: "● EN EL AIRE" / "IA · TU RADIO PERSONAL". */
@Composable
private fun DjEyebrow(active: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (active) {
            Box(Modifier.size(7.dp).background(Color(0xFFFF4D6D), CircleShape))
        }
        Text(
            stringResource(if (active) Res.string.dj_eyebrow_on else Res.string.dj_eyebrow_off),
            color = if (active) Color(0xFFFF4D6D) else cs.primary,
            fontFamily = monoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.8.sp,
        )
    }
}

/** Tarjeta grande de Inicio: abre la hoja del DJ. */
@Composable
fun DjHeroCard(
    modifier: Modifier = Modifier,
    dataStoreManager: DataStoreManager = koinInject<DataStoreManager>(),
) {
    val aiDj by dataStoreManager.aiDj.collectAsState(DataStoreManager.FALSE)
    val active = aiDj == DataStoreManager.TRUE
    var showSheet by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val dark = LocalIsDarkTheme.current
    val accent = cs.secondary
    Surface(
        onClick = { showSheet = true },
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (dark) cs.outline.copy(alpha = 0.73f) else cs.outlineVariant),
        color = cs.surface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DjStudioArt(Modifier.size(width = 84.dp, height = 62.dp).clip(RoundedCornerShape(7.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(Res.string.dj_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(if (active) Res.string.dj_active else Res.string.home_dj_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(width = 38.dp, height = 28.dp).border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MaKaDiMiIcons.PlayArrow, null, tint = accent, modifier = Modifier.size(19.dp))
            }
        }
    }
    if (showSheet) DjSheet(onDismiss = { showSheet = false })
}

@Composable
private fun DjStudioArt(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.radialGradient(
                listOf(Color(0xFF367AAE), Color(0xFF103258), Color(0xFF050D1B)),
                center = Offset(w * 0.44f, h * 0.16f),
                radius = w * 0.75f,
            ),
        )
        drawLine(Color(0xFF4381A8), Offset(0f, h * 0.83f), Offset(w, h * 0.83f), strokeWidth = 1.dp.toPx())
        drawOval(Color(0xFF326F9F), topLeft = Offset(w * 0.05f, h * 0.85f), size = Size(w * 0.29f, h * 0.08f))
        drawOval(Color(0xFF326F9F), topLeft = Offset(w * 0.66f, h * 0.85f), size = Size(w * 0.29f, h * 0.08f))
        val silhouette = Path().apply {
            moveTo(w * 0.17f, h)
            quadraticTo(w * 0.22f, h * 0.67f, w * 0.41f, h * 0.62f)
            lineTo(w * 0.59f, h * 0.62f)
            quadraticTo(w * 0.78f, h * 0.67f, w * 0.83f, h)
            close()
        }
        val shadow = Color(0xFF060D18)
        drawPath(silhouette, shadow)
        drawOval(shadow, topLeft = Offset(w * 0.38f, h * 0.22f), size = Size(w * 0.24f, h * 0.46f))
        drawArc(
            Color(0xFF8BC2E9), 180f, 180f, false,
            topLeft = Offset(w * 0.365f, h * 0.21f),
            size = Size(w * 0.27f, h * 0.46f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
        )
        drawLine(shadow, Offset(w * 0.37f, h * 0.44f), Offset(w * 0.37f, h * 0.57f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(shadow, Offset(w * 0.63f, h * 0.44f), Offset(w * 0.63f, h * 0.57f), 3.dp.toPx(), StrokeCap.Round)
    }
}

/** Una línea de la lista "qué hace el DJ": punto de color + texto. */
@Composable
private fun DjFeatureRow(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(LeafShapeSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(auroraBrush()))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

/**
 * La hoja del DJ. "Empezar" activa al locutor y arranca una sesión desde una canción tuya
 * (favoritas o más escuchadas). La cola se arma con TUS gustos: canciones tuyas intercaladas con
 * las que la IA propone del mismo estilo; ya no se usa la radio relacionada de YouTube Music, que
 * se iba derivando a otros géneros.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DjSheet(
    onDismiss: () -> Unit,
    dataStoreManager: DataStoreManager = koinInject<DataStoreManager>(),
    songRepository: SongRepository = koinInject<SongRepository>(),
    sharedViewModel: SharedViewModel = koinInject<SharedViewModel>(),
    djQueueBuilder: DjQueueBuilder = koinInject<DjQueueBuilder>(),
    history: com.kaspercito.domain.repository.AnalyticsRepository = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val moodFlow = remember(dataStoreManager) { dataStoreManager.musicOption(MusicOption.MOOD) }
    val mood by moodFlow.collectAsState("0")
    val options = listOf("Flow", stringResource(Res.string.flow_study), "Gaming", stringResource(Res.string.flow_sleep),
        stringResource(Res.string.flow_travel), stringResource(Res.string.flow_train), stringResource(Res.string.flow_surprise))
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val aiDj by dataStoreManager.aiDj.collectAsState(DataStoreManager.FALSE)
    val active = aiDj == DataStoreManager.TRUE
    var message by remember { mutableStateOf<String?>(null) }
    var starting by remember { mutableStateOf(false) }
    var request by remember { mutableStateOf("") }
    val styleRaw by remember(dataStoreManager) { dataStoreManager.getString("dj_style_v2") }.collectAsState(null)
    val discoveryRaw by remember(dataStoreManager) { dataStoreManager.getString("dj_discovery_v2") }.collectAsState(null)
    val style = styleRaw?.toIntOrNull()?.coerceIn(0, 2) ?: 0
    val discovery = discoveryRaw?.toIntOrNull()?.coerceIn(0, 2) ?: 1
    val needKeyText = stringResource(Res.string.dj_need_key)
    val noSongsText = stringResource(Res.string.dj_no_songs)
    val emptyMix = stringResource(Res.string.pulse_empty)
    val mixError = stringResource(Res.string.pulse_error)
    val saveError = stringResource(Res.string.studio_write_error)
    fun saveOption(key: String, index: String) {
        scope.launch {
            try {
                dataStoreManager.putString(key, index.toString())
                if (message == saveError) message = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                message = saveError
            }
        }
    }
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = LeafShapeLarge) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DjOrb(active = active || starting, size = 96.dp)
            DjEyebrow(active)
            Text(
                stringResource(Res.string.dj_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
            )
            Text(
                stringResource(if (active) Res.string.dj_active else Res.string.dj_description),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            DjEqualizer(active = active || starting, modifier = Modifier.height(32.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DjFeatureRow(stringResource(Res.string.dj_feature_taste))
                DjFeatureRow(stringResource(Res.string.dj_feature_voice))
                DjFeatureRow(stringResource(Res.string.dj_feature_fresh))
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { index, text ->
                    androidx.compose.material3.FilterChip(
                        selected = mood == index.toString(),
                        onClick = { scope.launch { dataStoreManager.setMusicOption(MusicOption.MOOD, index.toString()) } },
                        label = { Text(text) },
                    )
                }
            }
            val interval by remember(dataStoreManager) { dataStoreManager.djEveryTracks }.collectAsState(3)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.dj_every_tracks), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf(1, 3, 5, 10) + interval).distinct().sorted().forEach { count ->
                        MusicPill(
                            if (count == 1) stringResource(Res.string.dj_every_song)
                            else stringResource(Res.string.dj_every_tracks_value, count.toString()),
                            count == interval,
                            { scope.launch {
                                try {
                                    dataStoreManager.setDjEveryTracks(count)
                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    message = saveError
                                }
                            } },
                            enabled = !starting,
                        )
                    }
                }
            }
            androidx.compose.material3.OutlinedTextField(
                value = request, onValueChange = { request = it.take(180) },
                label = { Text(stringResource(Res.string.studio_request)) },
                trailingIcon = { DjDictation { request = it.take(180) } },
                placeholder = { Text(stringResource(Res.string.studio_example)) },
                supportingText = { Text(stringResource(Res.string.studio_request_note)) },
                modifier = Modifier.fillMaxWidth(), maxLines = 3,
            )
            var explain by remember { mutableStateOf(false) }
            androidx.compose.material3.TextButton(onClick = { explain = !explain }) {
                Text(stringResource(Res.string.dj_learning))
            }
            if (explain) {
                val tracking by dataStoreManager.localTrackingEnabled.collectAsState(DataStoreManager.FALSE)
                if (tracking == DataStoreManager.TRUE) {
                    val sample by remember(history) {
                        kotlinx.coroutines.flow.flow {
                            emit(history.getPlaybackEventsByOffset(0, 200).first())
                        }.catch { emit(emptyList()) }
                    }.collectAsState(null)
                    sample?.let { rows ->
                        val complete = rows.count { it.durationSecond > 0 && it.listenedSecond >= .85 * it.durationSecond }
                        val skipped = rows.count { it.durationSecond >= 60 && it.listenedSecond in 1L..12L }
                        Text(stringResource(Res.string.dj_evidence, rows.size, complete, skipped), color = cs.primary)
                    }
                    Text(stringResource(Res.string.dj_explain), style = MaterialTheme.typography.bodyMedium)
                } else Text(stringResource(Res.string.dj_private))
            }
            if (getPlatform() == Platform.Android) {
                val choice by remember(dataStoreManager) { dataStoreManager.getString(DjVoice.KEY) }.collectAsState(null)
                val backup by remember(dataStoreManager) { dataStoreManager.getString(DjVoice.SYSTEM) }.collectAsState(null)
                val configured by remember(dataStoreManager) {
                    dataStoreManager.djVoiceDeepgramKey.map { it.isNotBlank() }
                }.collectAsState(false)
                Text(stringResource(if (configured) Res.string.dj_spanish_voice else Res.string.dj_connect_voice))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DjVoice.entries.forEach { voice ->
                        MusicPill(voice.label, DjVoice.selected(choice) == voice, {
                            saveOption(DjVoice.KEY, voice.name)
                        }, enabled = !starting)
                    }
                }
                androidx.compose.material3.FilterChip(backup == "1", {
                    saveOption(DjVoice.SYSTEM, if (backup == "1") "0" else "1")
                }, { Text(stringResource(if (backup == "1") Res.string.dj_allow_system else Res.string.dj_neural_only)) })
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Res.string.studio_relaxed, Res.string.studio_host, Res.string.studio_short).forEachIndexed { i, text ->
                    androidx.compose.material3.FilterChip(style == i, { saveOption("dj_style_v2", i.toString()) }, { Text(stringResource(text)) })
                }
            }
            Text(stringResource(Res.string.discover_level), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Res.string.discover_known, Res.string.flow_balanced, Res.string.discover_explore).forEachIndexed { i, label ->
                    MusicPill(stringResource(label), i == discovery, {
                        saveOption("dj_discovery_v2", i.toString())
                    }, enabled = !starting)
                }
            }
            Text(stringResource(Res.string.discover_info), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            message?.let {
                Text(it, color = cs.error, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !starting,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    disabledContainerColor = cs.surfaceContainerHighest,
                    disabledContentColor = cs.onSurface,
                ),
                onClick = {
                    scope.launch {
                        starting = true
                        try {
                            if (dataStoreManager.aiApiKey.first().isBlank()) {
                                message = needKeyText
                                return@launch
                            }
                            val rejected = dataStoreManager.musicOption(MusicOption.DISLIKED).first().lines().toSet()
                            DjSession.rejected = rejected
                            val events = if (dataStoreManager.localTrackingEnabled.first() == DataStoreManager.TRUE) {
                                history.getPlaybackEventsByOffset(0, 200).first()
                            } else emptyList()
                            val completed = events.filter { it.durationSecond > 0 && it.listenedSecond >= it.durationSecond * 0.85 }
                                .map { it.videoId }.toSet()
                            val skipped = events.filter { it.durationSecond >= 60 && it.listenedSecond in 1L..12L }
                                .groupingBy { it.videoId }.eachCount().filterValues { it >= 2 }.keys - completed
                            val liked = songRepository.getLikedSongs().first().filterNot { it.videoId in rejected || it.videoId in skipped }
                                .sortedByDescending { it.videoId in completed }
                            val played = songRepository.getMostPlayedSongs().first().filterNot { it.videoId in rejected || it.videoId in skipped }
                                .sortedByDescending { it.videoId in completed }
                            val scenario = listOf("", "instrumental focus, minimal vocals", "energetic gaming", "gentle sleep, low tempo",
                                "road trip", "intense workout", "surprise me with adjacent genres and unfamiliar artists")
                                .getOrNull(mood.toIntOrNull() ?: 0).orEmpty()
                            val direction = buildString {
                                append(when (discovery) {
                                    0 -> "Favor familiar artists and their deeper cuts."
                                    2 -> "Prioritize new artists with related sounds and avoid obvious hits."
                                    else -> "Balance familiar artists with adjacent discoveries."
                                })
                                if (scenario.isNotBlank()) append("\nSession priority: ").append(scenario)
                                if (request.isNotBlank()) append("\nMusical request: ").append(request.trim())
                            }
                            val personality = listOf(
                                "Warm, conversational, like a friend. No promotional phrases.",
                                "Energetic radio host. Connect the artists without inventing trivia.",
                                "One short sentence about the next song, no introduction."
                            )[style]
                            val recentTracks = events.filter { it.listenedSecond > 0 }.map { it.videoId }.distinct()
                            val recentIds = recentTracks.take(if (discovery == 2) 36 else 12).toSet()
                            val ratings = dataStoreManager.songRatings.first()
                            val (weights, seed) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                val candidates = (played.take(12) + liked).distinctBy { it.videoId }
                                val fresh = candidates.filterNot { it.videoId in recentIds }
                                val scores = djWeights(liked + played, events, ratings, com.kaspercito.domain.extension.now().hour, discovery)
                                scores to fresh.ifEmpty { candidates }.maxByOrNull {
                                    (scores[it.videoId] ?: 0) + kotlin.random.Random.nextInt(24)
                                }
                            }
                            if (seed == null) {
                                message = noSongsText
                                return@launch
                            }
                            message = null
                            // Tus gustos: el DJ los usa para que sus comentarios suenen a ti.
                            val observed = events.count { it.videoId == seed.videoId && it.listenedSecond >= 30 }
                            DjSession.tasteProfile = buildTasteProfile(liked, played) + direction +
                                "\nPresenter style: " + personality + if (observed > 0)
                                    "\nIn the recent sample: " + seed.displayName() + " played at least 30 seconds " + observed + " times."
                                else "\nDo not invent listening counts."
                            DjSession.suggestionTaste = buildSuggestionTaste(liked, played) + direction
                            // Tus canciones (favoritas y más escuchadas) ancladas a la cola.
                            val own = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                pulseMix(liked + played, rejected + skipped + seed.videoId, recentIds, limit = 100, weights = weights)
                            }
                            val suggestions =
                                djQueueBuilder.suggestions(
                                    taste = buildSuggestionTaste(liked, played) + direction,
                                    seed = seed.displayName(),
                                    avoidTitles = own.shuffled().take(40).map { it.displayName() },
                                    avoidIds = own.map { it.videoId }.toSet() + recentTracks.take(100) + rejected + skipped + seed.videoId,
                                )
                            // Si ya estaba encendido, se apaga un instante para que vuelva a "encenderse" y saludar.
                            if (active) {
                                dataStoreManager.setAiDj(false)
                                kotlinx.coroutines.delay(400)
                            }
                            dataStoreManager.setAiDj(true)
                            kotlinx.coroutines.delay(200)
                            sharedViewModel.startDjSession(
                                seed = seed.toTrack(),
                                own = own.map { it.toTrack() },
                                suggestions = suggestions,
                            )
                            onDismiss()
                        } finally {
                            starting = false
                        }
                    }
                },
            ) {
                if (starting) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = cs.onSurface)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.dj_preparing), color = cs.onSurface)
                } else {
                    Text(stringResource(Res.string.dj_start), color = cs.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !starting,
                onClick = {
                    scope.launch {
                        starting = true
                        message = null
                        try {
                            val tracks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                val blocked = dataStoreManager.musicOption(MusicOption.DISLIKED).first().lines().toSet()
                                val downloads = songRepository.getDownloadedSongs().first().orEmpty()
                                val historyRows = if (dataStoreManager.localTrackingEnabled.first() == DataStoreManager.TRUE)
                                    history.getPlaybackEventsByOffset(0, 200).first() else emptyList()
                                val recent = historyRows.filter { it.listenedSecond > 0 }.map { it.videoId }.distinct().take(12).toSet()
                                val weights = djWeights(downloads, historyRows, dataStoreManager.songRatings.first(),
                                    com.kaspercito.domain.extension.now().hour, discovery)
                                pulseMix(downloads, blocked, recent, weights = weights)
                                    .map { it.toTrack() }
                            }
                            if (tracks.isEmpty()) {
                                message = emptyMix
                                return@launch
                            }
                            dataStoreManager.setAiDj(false)
                            sharedViewModel.startDjSession(
                                seed = tracks.first(),
                                own = emptyList(),
                                suggestions = kotlinx.coroutines.flow.flow {
                                    for (track in tracks.drop(1)) emit(track)
                                },
                            )
                            onDismiss()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            message = mixError
                        } finally {
                            starting = false
                        }
                    }
                },
            ) { Text(stringResource(Res.string.pulse_mix), color = cs.primary) }
            if (active) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            dataStoreManager.setAiDj(false)
                            onDismiss()
                        }
                    },
                ) { Text(stringResource(Res.string.dj_stop)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun SongEntity.displayName(): String {
    val artist = artistName?.firstOrNull { it.isNotBlank() }
    return if (artist != null) "$artist - $title" else title
}

/**
 * Gustos para el modelo que sugiere canciones: artistas más repetidos y una muestra de
 * favoritas con su artista, para que se mantenga en el mismo estilo.
 */
private fun buildSuggestionTaste(
    liked: List<SongEntity>,
    played: List<SongEntity>,
): String {
    val sample = (played.take(8) + liked.shuffled().take(12))
        .distinctBy { it.videoId }
        .map { it.displayName() }
    val scores = mutableMapOf<String, Int>()
    fun credit(song: SongEntity, points: Int) {
        song.artistName.orEmpty().map(String::trim).filter(String::isNotEmpty).distinct().forEach {
            scores[it] = scores.getOrElse(it) { 0 } + points
        }
    }
    liked.forEach { credit(it, 2) }
    played.take(30).forEachIndexed { index, song -> credit(song, 4 - index / 10) }
    val topArtists = scores.entries.sortedByDescending { it.value }.take(12).map { it.key }
    return buildString {
        if (topArtists.isNotEmpty()) append("Artistas que más escucha: ").append(topArtists.joinToString(", ")).append(". ")
        if (sample.isNotEmpty()) append("Canciones que le gustan: ").append(sample.joinToString("; ")).append('.')
    }.trim().ifEmpty { "sin datos" }
}

/**
 * Resumen de los gustos del oyente para el locutor: sus artistas más repetidos y algunas de sus
 * canciones favoritas (o, si aún no tiene favoritas, las más escuchadas).
 */
private fun buildTasteProfile(
    liked: List<SongEntity>,
    played: List<SongEntity>,
): String? {
    val topArtists =
        (liked + played)
            .flatMap { it.artistName.orEmpty() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
    val favoriteSongs =
        liked
            .ifEmpty { played }
            .shuffled()
            .take(5)
            .map { it.title }
    val text =
        buildString {
            if (topArtists.isNotEmpty()) append("artistas que más escucha: ").append(topArtists.joinToString(", ")).append(". ")
            if (favoriteSongs.isNotEmpty()) append("canciones que le gustan: ").append(favoriteSongs.joinToString(", ")).append('.')
        }.trim()
    return text.ifEmpty { null }
}

@Composable
internal expect fun DjDictation(onText: (String) -> Unit)
