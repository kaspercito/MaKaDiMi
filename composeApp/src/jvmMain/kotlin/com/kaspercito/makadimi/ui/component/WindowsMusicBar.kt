package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kaspercito.makadimi.extension.DesktopWindowChrome
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.ui.navigation.destination.home.*
import com.kaspercito.makadimi.ui.navigation.destination.search.SearchDestination
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import java.awt.MouseInfo
import java.awt.Window

@Composable
internal fun WindowsMusicBar(
    nav: NavController, window: Window, state: WindowState, dark: Boolean,
    requester: FocusRequester, onQuery: (String) -> Unit, onClose: () -> Unit,
) {
    val ink = if (dark) Color(0xFFE9EDF6) else Color(0xFF172032)
    val surface = if (dark) Color(0xFF090C15) else Color(0xFFF5F7FA)
    val accent = if (dark) Color(0xFF86EDDF) else Color(0xFF006D65)
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    val entry by nav.currentBackStackEntryAsState()
    val maximized = state.placement == WindowPlacement.Maximized
    fun maximize() {
        state.placement = if (state.placement == WindowPlacement.Maximized)
            WindowPlacement.Floating else WindowPlacement.Maximized
    }
    fun submit() {
        if (nav.currentDestination == null) return
        focus.clearFocus()
        if (nav.currentDestination?.hasRoute(SearchDestination::class) != true) {
            nav.navigate(SearchDestination) { launchSingleTop = true }
        }
        onQuery(query.trim())
        query = ""
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(DesktopWindowChrome.TITLE_BAR_HEIGHT_DP.dp)
        .background(surface), contentAlignment = Alignment.Center) {
        // Only unoccupied space moves the window. Text selection and buttons consume their own events.
        Box(Modifier.matchParentSize()
            .pointerInput(window) { detectTapGestures(onDoubleTap = { maximize() }) }
            .pointerInput(window) {
                var x = 0
                var y = 0
                detectDragGestures(onDragStart = {
                    val point = MouseInfo.getPointerInfo().location
                    x = point.x - window.x
                    y = point.y - window.y
                }) { change, _ ->
                    change.consume()
                    val point = MouseInfo.getPointerInfo().location
                    if (state.placement == WindowPlacement.Maximized) {
                        state.placement = WindowPlacement.Floating
                        x = (state.size.width.toPx() / 2).toInt()
                        y = 18.dp.roundToPx()
                    }
                    window.setLocation(point.x - x, point.y - y)
                }
            })
        val wide = maxWidth >= 780.dp
        val hasSearch = maxWidth >= 500.dp
        val side = if (wide) 222.dp else 135.dp
        Row(Modifier.align(Alignment.CenterStart).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val back = entry != null && nav.previousBackStackEntry != null
            IconButton({ nav.popBackStack() }, enabled = back, modifier = Modifier.size(36.dp)) {
                Icon(MaKaDiMiIcons.ArrowBackIosNew, stringResource(Res.string.win_back), Modifier.size(17.dp),
                    tint = ink.copy(alpha = if (back) .95f else .32f))
            }
            if (wide) IconButton({ nav.navigate(RecentlySongsDestination) { launchSingleTop = true } },
                enabled = entry != null, modifier = Modifier.size(36.dp)) {
                Icon(MaKaDiMiIcons.History, stringResource(Res.string.home_history), Modifier.size(20.dp), tint = ink)
            }
        }
        Row(Modifier.widthIn(max = 540.dp).width((maxWidth - side * 2).coerceAtLeast(68.dp)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton({
                focus.clearFocus()
                nav.navigate(HomeDestination) { popUpTo(nav.graph.startDestinationId); launchSingleTop = true }
            }, enabled = entry != null, modifier = Modifier.size(35.dp).background(ink.copy(alpha = .09f), CircleShape)) {
                Icon(MaKaDiMiIcons.Home, stringResource(Res.string.home), Modifier.size(20.dp),
                    tint = if (entry?.destination?.hasRoute(HomeDestination::class) == true) accent else ink)
            }
            Row(Modifier.weight(1f).height(36.dp).clip(CircleShape).background(ink.copy(alpha = .09f)),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton({ if (query.isBlank() && hasSearch) requester.requestFocus() else submit() },
                    modifier = Modifier.size(36.dp)) {
                    Icon(MaKaDiMiIcons.Search, stringResource(Res.string.search), Modifier.size(20.dp), tint = ink)
                }
                BasicTextField(query, { query = it.take(180) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = ink, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.weight(1f).focusRequester(requester).onPreviewKeyEvent {
                        when {
                            it.type != KeyEventType.KeyDown -> false
                            it.key == Key.Enter || it.key == Key.NumPadEnter -> { submit(); true }
                            it.key == Key.Escape -> { query = ""; focus.clearFocus(); true }
                            else -> false
                        }
                    }, decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text(stringResource(Res.string.win_find),
                                color = ink.copy(alpha = .7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            inner()
                        }
                    })
                if (query.isNotEmpty()) IconButton({ query = "" }, Modifier.size(34.dp)) {
                    Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_clear), Modifier.size(16.dp), tint = ink)
                } else if (wide) Text("Ctrl K", Modifier.padding(end = 14.dp), color = ink.copy(alpha = .68f), fontSize = 11.sp)
            }
        }
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            if (wide) {
                IconButton({ nav.navigate(NotificationDestination) { launchSingleTop = true } },
                    enabled = entry != null, modifier = Modifier.size(36.dp)) {
                    Icon(MaKaDiMiIcons.Notifications, stringResource(Res.string.notification), Modifier.size(20.dp), tint = ink)
                }
                Spacer(Modifier.width(12.dp))
            }
            IconButton({ state.isMinimized = true }, Modifier.width(40.dp)) {
                Icon(MaKaDiMiIcons.Remove, stringResource(Res.string.win_min), Modifier.size(17.dp), tint = ink)
            }
            IconButton({ maximize() }, Modifier.width(40.dp)) {
                Canvas(Modifier.size(12.dp), contentDescription = stringResource(if (maximized) Res.string.win_restore else Res.string.win_max)) {
                    val stroke = Stroke(1.dp.toPx())
                    val shift = if (maximized) 2.dp.toPx() else 0f
                    val square = androidx.compose.ui.geometry.Size(size.width - shift, size.height - shift)
                    if (maximized) drawRect(ink, androidx.compose.ui.geometry.Offset(shift, 0f), square, style = stroke)
                    val origin = androidx.compose.ui.geometry.Offset(0f, shift)
                    drawRect(surface, origin, square)
                    drawRect(ink, origin, square, style = stroke)
                }
            }
            IconButton(onClose, Modifier.width(42.dp)) {
                Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_close), Modifier.size(17.dp), tint = ink)
            }
        }
    }
}
