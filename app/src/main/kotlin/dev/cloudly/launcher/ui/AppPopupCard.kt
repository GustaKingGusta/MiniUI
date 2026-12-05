package dev.cloudly.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.AppShortcut
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.notifications.NotificationPreview
import dev.cloudly.launcher.settings.LauncherSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppPopupCard(
    entry: AppEntry,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    notification: NotificationPreview?,
    onLaunchShortcut: (AppShortcut) -> Unit,
    onOpenApp: () -> Unit,
    onManage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shortcuts by produceState(initialValue = emptyList<AppShortcut>(), entry.key) {
        value = repository.shortcuts(entry)
    }
    var visible by remember { mutableStateOf(false) }
    var shortcutsShown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(shortcuts) {
        if (shortcuts.isNotEmpty()) {
            delay(120)
            shortcutsShown = true
        }
    }
    fun close() {
        if (!visible) return
        visible = false
        scope.launch {
            delay(160)
            onDismiss()
        }
    }
    BackHandler { close() }
    val cardShape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { close() }
        )
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(initialScale = 0.92f) + fadeIn(),
            exit = scaleOut(targetScale = 0.92f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Column(
                Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xE6141418))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(
                        entry = entry,
                        repository = repository,
                        iconCache = iconCache,
                        size = 52.dp,
                        iconPack = settings.iconPackPackage,
                        themedIcons = settings.themedIcons,
                        iconShape = settings.iconShape,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = settings.customLabels[entry.key] ?: entry.label,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = entry.packageName,
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (notification != null) {
                    Spacer(Modifier.height(14.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = notification.title ?: "Notificação",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        notification.text?.let {
                            Text(
                                text = it,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenApp() }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Abrir app", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (shortcuts.isNotEmpty()) {
                    Text(
                        "Atalhos",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                    )
                    Column(
                        Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        shortcuts.forEachIndexed { index, shortcut ->
                            AnimatedVisibility(
                                visible = shortcutsShown,
                                enter = fadeIn(tween(180, delayMillis = index * 40)) +
                                    expandVertically(tween(180, delayMillis = index * 40)),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onLaunchShortcut(shortcut) }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = shortcut.label,
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        null,
                                        tint = Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onManage() }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Gerenciar app",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Rounded.MoreVert,
                        null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
