@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personallife.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
        verticalArrangement = Arrangement.spacedBy(Spacing.unit),
    ) { content() }
}

@Composable
fun LifeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = lifePalette
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.sizeIn(minWidth = Spacing.circle, minHeight = Spacing.circle).testTag(testTag).alpha(if (enabled) 1f else .48f)
            .toggleable(selected, enabled, role = Role.Checkbox) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = if (selected) palette.tint(lifeDarkMode) else colors.surface,
            contentColor = if (selected) palette.ink(lifeDarkMode) else colors.onSurfaceVariant,
            shape = CircleShape,
            shadowElevation = if (lifeDarkMode) 0.dp else 1.dp,
        ) {
            Text(
                label, Modifier.padding(horizontal = 10.dp, vertical = Spacing.unit),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
fun RoundIconButton(
    icon: Symbol,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = lifePalette
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.size(Spacing.touch).testTag(testTag).alpha(if (enabled) 1f else .48f)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (primary) palette.action else colors.surface,
            contentColor = if (primary) palette.onAction else colors.onSurface,
            modifier = Modifier.size(Spacing.circle),
            shadowElevation = if (lifeDarkMode) 0.dp else 1.dp,
        ) {
            Box(contentAlignment = Alignment.Center) { SymbolIcon(icon, filled = primary) }
        }
    }
}

@Composable
fun LifeCta(
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Symbol? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = Spacing.action).testTag(testTag),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = lifePalette.action, contentColor = lifePalette.onAction,
        ),
    ) {
        if (icon != null) {
            SymbolIcon(icon, size = Spacing.iconSmall)
            Spacer(Modifier.width(Spacing.unit))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Keeps a primary action below a scrollable body. Insets are owned by the screen or sheet. */
@Composable
fun StickyActionLayout(
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxWidth().padding(vertical = Spacing.unit)) { action() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeSheet(onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    LifeSheet(onDismissRequest, null, content)
}

@Composable
fun LifeSheet(
    onDismissRequest: () -> Unit,
    state: androidx.compose.material3.SheetState?,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        onDismissRequest = onDismissRequest,
        sheetState = state ?: rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = {
            val width = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(.55f) }
            androidx.compose.runtime.LaunchedEffect(width) {
                width.animateTo(1f, androidx.compose.animation.core.tween(260))
            }
            Box(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(38.dp, 5.dp).graphicsLayer { scaleX = width.value }.background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .55f), CircleShape))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = Spacing.hero, topEnd = Spacing.hero),
        content = content,
    )
}

@Composable
fun LifeAccordion(
    title: String,
    expanded: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Spacing.touch).testTag(testTag)
                .semantics { stateDescription = if (expanded) "Terbuka" else "Tertutup" }
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = Spacing.unit),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            SymbolIcon(if (expanded) Symbol.EXPAND_LESS else Symbol.EXPAND_MORE)
        }
        AnimatedVisibility(expanded) {
            Column(
                Modifier.fillMaxWidth().padding(bottom = Spacing.gap),
                verticalArrangement = Arrangement.spacedBy(Spacing.unit),
                content = content,
            )
        }
    }
}
