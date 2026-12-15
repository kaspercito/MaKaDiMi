package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kaspercito.makadimi.ui.icon.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun Chip(
    isAnimated: Boolean = false,
    isSelected: Boolean = false,
    text: String,
    onClick: () -> Unit,
) = MusicPill(text, isSelected, onClick, pending = isAnimated)

@Composable
internal fun MusicPill(
    text: String,
    active: Boolean,
    action: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    menu: Boolean = false,
    pending: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val glyph = icon ?: if (active) MaKaDiMiIcons.Check else null
    FilterChip(
        selected = active, onClick = action, enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceContainerHigh,
            labelColor = colors.onSurface,
            selectedContainerColor = colors.primary.copy(alpha = if (pending) .10f else .17f),
            selectedLabelColor = colors.primary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled, selected = active,
            borderColor = colors.outline.copy(alpha = .24f),
            selectedBorderColor = colors.primary.copy(alpha = .54f),
            selectedBorderWidth = 1.dp,
        ),
        leadingIcon = if (glyph == null) null else {
            { Icon(glyph, null, Modifier.size(17.dp), tint = if (active) colors.primary else colors.onSurfaceVariant) }
        },
        trailingIcon = if (!menu) null else {
            { Icon(MaKaDiMiIcons.KeyboardArrowDown, null, Modifier.size(16.dp),
                tint = if (active) colors.primary else colors.onSurfaceVariant) }
        },
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
    )
}

@Composable
internal fun MusicMenu(
    heading: String, labels: List<String>, current: Int, choose: (Int) -> Unit,
    modifier: Modifier = Modifier, icon: ImageVector = MaKaDiMiIcons.Sort,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(modifier) {
        val value = labels[current]
        MusicPill(if (compact && current == 0) heading else value, current != 0, { expanded = true },
            Modifier.semantics { contentDescription = "$heading, $value" }, icon, menu = true)
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(20.dp), containerColor = colors.surfaceContainerHigh) {
            Text(heading, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            labels.forEachIndexed { i, name ->
                DropdownMenuItem(
                    text = { Text(name, color = if (i == current) colors.primary else colors.onSurface) },
                    modifier = Modifier.semantics { selected = current == i },
                    trailingIcon = { if (i == current) Icon(MaKaDiMiIcons.Check, null, tint = colors.primary) },
                    onClick = { expanded = false; choose(i) },
                )
            }
        }
    }
}

@Composable
internal fun MusicSearch(value: String, hint: String, modifier: Modifier, update: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value, onValueChange = update, modifier = modifier, singleLine = true,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colors.surfaceContainerHigh,
            focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedBorderColor = colors.outline.copy(alpha = .22f),
        ),
        placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(MaKaDiMiIcons.Search, null, Modifier.size(20.dp)) },
        trailingIcon = if (value.isEmpty()) null else {
            { IconButton({ update("") }) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_clear)) } }
        },
    )
}
