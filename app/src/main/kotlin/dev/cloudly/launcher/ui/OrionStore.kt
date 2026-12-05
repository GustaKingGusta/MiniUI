package dev.cloudly.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.audio.LocalSoundEngine
import dev.cloudly.launcher.settings.LauncherLayoutMode
import dev.cloudly.launcher.settings.LauncherSettings

internal data class BentoEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
)

private fun colorFor(key: String): Color = when (key) {
    "HOME" -> Color(0xFF6EE7B7)
    "CLOCK" -> Color(0xFF8BE9F2)
    "APPEARANCE" -> Color(0xFFD0BCFF)
    "ALPHABET" -> Color(0xFF5EEAD4)
    "SUPERNOVA" -> Color(0xFF93C5FD)
    "ARCADE" -> Color(0xFFFFD54F)
    "APPS" -> Color(0xFF86EFAC)
    else -> Color(0xFFCBD5E1)
}

internal fun bentoEntries(): List<BentoEntry> =
    SettingsCategory.entries.map {
        BentoEntry(it.name, it.title, it.subtitle, it.icon, colorFor(it.name))
    } + BentoEntry(
        key = "ARCADE",
        title = "MiniUI Arcade",
        subtitle = "Jogos, ROMs, emuladores e gamepad",
        icon = MiniIcons.Gamepad,
        color = colorFor("ARCADE"),
    )

@Composable
internal fun OrionHeader(
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)) {
        Text(
            "MiniUI",
            color = Color.White,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.5).sp,
        )
        Text(
            "2.0",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    "100% Offline · Motor 120Hz",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isDefaultLauncher) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else Color(0xFFFFB74D).copy(alpha = 0.16f)
                    )
                    .clickable(onClick = onRequestDefault)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    if (isDefaultLauncher) "Launcher padrão ✓" else "Definir como padrão",
                    color = if (isDefaultLauncher) MaterialTheme.colorScheme.primary else Color(0xFFFFB74D),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
internal fun OrionQuickToggles(
    settings: LauncherSettings,
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenArcade: () -> Unit,
    onSwitchLauncher: () -> Unit,
    onShockwave: () -> Unit = {},
) {
    val sound = LocalSoundEngine.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickPill(
            label = "Modo: ${settings.launcherLayoutMode.label}",
            active = settings.launcherLayoutMode == LauncherLayoutMode.SUPERNOVA,
        ) {
            sound?.playChime()
            onShockwave()
            update {
                it.copy(
                    launcherLayoutMode = if (it.launcherLayoutMode == LauncherLayoutMode.VERTICAL) {
                        LauncherLayoutMode.SUPERNOVA
                    } else {
                        LauncherLayoutMode.VERTICAL
                    }
                )
            }
        }
        QuickPill(label = "Auto DPI", active = settings.autoDpiEnabled) {
            sound?.playPop()
            update { it.copy(autoDpiEnabled = !it.autoDpiEnabled) }
        }
        QuickPill(label = "Som de Toque", active = settings.soundEffectsEnabled) {
            update { it.copy(soundEffectsEnabled = !it.soundEffectsEnabled) }
            if (!settings.soundEffectsEnabled) sound?.playTap()
        }
        QuickPill(label = "Vibração", active = settings.hapticsEnabled) {
            sound?.playPop()
            update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
        }
        QuickPill(label = "Boost 120Hz", active = settings.boostRefreshRate) {
            sound?.playPop()
            update { it.copy(boostRefreshRate = !it.boostRefreshRate) }
        }
        QuickPill(label = "Abrir Arcade", active = false, onClick = {
            sound?.playArcadeBlip()
            onOpenArcade()
        })
        QuickPill(label = "Trocar Launcher", active = false, onClick = {
            sound?.playPop()
            onSwitchLauncher()
        })
    }
}

@Composable
private fun QuickPill(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.75f),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else Color.White.copy(alpha = 0.07f)
            )
            .border(
                1.dp,
                if (active) Color.Transparent else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
internal fun OrionBentoGrid(
    order: List<String>,
    reorderMode: Boolean,
    onToggleReorder: () -> Unit,
    onOpen: (String) -> Unit,
    onReorder: (Int, Int) -> Unit,
) {
    val entries = bentoEntries().associateBy { it.key }
    val ordered = order.mapNotNull { entries[it] }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Explorar",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (reorderMode) "Concluir" else "Reorganizar",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .clickable(onClick = onToggleReorder)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        var index = 0
        while (index < ordered.size) {
            val wide = index % 3 == 0
            if (wide || index == ordered.lastIndex) {
                BentoCard(
                    entry = ordered[index],
                    index = index,
                    tall = true,
                    reorderMode = reorderMode,
                    onOpen = { onOpen(ordered[index].key) },
                    onReorder = onReorder,
                )
                index++
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoCard(
                        entry = ordered[index],
                        index = index,
                        tall = false,
                        reorderMode = reorderMode,
                        onOpen = { onOpen(ordered[index].key) },
                        onReorder = onReorder,
                        modifier = Modifier.weight(1f),
                    )
                    if (index + 1 <= ordered.lastIndex) {
                        BentoCard(
                            entry = ordered[index + 1],
                            index = index + 1,
                            tall = false,
                            reorderMode = reorderMode,
                            onOpen = { onOpen(ordered[index + 1].key) },
                            onReorder = onReorder,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                index += 2
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BentoCard(
    entry: BentoEntry,
    index: Int,
    tall: Boolean,
    reorderMode: Boolean,
    onOpen: () -> Unit,
    onReorder: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .height(if (tall) 112.dp else 96.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(entry.color.copy(alpha = 0.22f), Color(0xFF131318))
                )
            )
            .border(1.dp, entry.color.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(if (tall) 34.dp else 28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(entry.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    entry.icon,
                    null,
                    tint = entry.color,
                    modifier = Modifier.size(if (tall) 19.dp else 16.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (reorderMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "▲",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { if (index > 0) onReorder(index, index - 1) }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                    Text(
                        "▼",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onReorder(index, index + 1) }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Column {
            Text(
                entry.title,
                color = Color.White,
                fontSize = if (tall) 15.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                entry.subtitle,
                color = Color.White.copy(alpha = 0.45f),
                fontSize = if (tall) 11.sp else 9.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}
