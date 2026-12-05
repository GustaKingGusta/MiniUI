package dev.cloudly.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.R
import dev.cloudly.launcher.data.normalizeForSort

internal val CardBackground = Color(0xFF121216)
internal val CardBorder = Color.White.copy(alpha = 0.08f)

internal fun matchesQuery(query: String, title: String): Boolean {
    if (query.isBlank()) return true
    return normalizeForSort(title).contains(normalizeForSort(query), ignoreCase = true)
}

@Composable
internal fun SettingsSectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun GroupedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        content()
    }
}

@Composable
internal fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .bouncyPress(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun SettingsToggle(
    title: String,
    checked: Boolean,
    query: String,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit,
) {
    if (!matchesQuery(query, title)) return
    val soundEngine = dev.cloudly.launcher.audio.LocalSoundEngine.current
    GroupedCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp)
                subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) }
            }
            Switch(
                checked = checked,
                onCheckedChange = {
                    soundEngine?.playPop()
                    onChange(it)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> SettingsChoice(
    title: String,
    options: List<T>,
    selected: T,
    query: String,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    if (!matchesQuery(query, title)) return
    val soundEngine = dev.cloudly.launcher.audio.LocalSoundEngine.current
    GroupedCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Text(title, color = Color.White, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    FilterChip(
                        selected = option == selected,
                        onClick = {
                            soundEngine?.playPop()
                            onSelect(option)
                        },
                        label = { Text(label(option), fontSize = 12.sp, maxLines = 1) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    query: String,
    display: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    if (!matchesQuery(query, title)) return
    var local by remember(value) { mutableFloatStateOf(value) }
    GroupedCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text(display(local), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            }
            Slider(
                value = local,
                onValueChange = {
                    local = it
                    onChange(it)
                },
                valueRange = range,
            )
        }
    }
}

@Composable
internal fun SettingsAction(
    icon: ImageVector? = null,
    title: String,
    query: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    if (!matchesQuery(query, title)) return
    GroupedCard {
        Row(
            Modifier
                .fillMaxWidth()
                .bouncyPress(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp)
                subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun SettingsColorRow(
    title: String,
    color: Color,
    query: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    if (!matchesQuery(query, title)) return
    GroupedCard {
        Row(
            Modifier
                .fillMaxWidth()
                .bouncyPress(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp)
                subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) }
            }
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun CreatorCard(
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(26.dp))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_launcher),
                contentDescription = "MiniUI",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("MiniUI v2.0", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Criado por GustaKingGusta", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (isDefaultLauncher) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else Color.White.copy(alpha = 0.07f)
                )
                .clickable(onClick = onRequestDefault)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isDefaultLauncher) MaterialTheme.colorScheme.primary else Color(0xFFFFB74D))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isDefaultLauncher) "Launcher padrão ativo" else "Definir como launcher padrão",
                color = if (isDefaultLauncher) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun CreatorFooter() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("MiniUI v2.0", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
        Text("Criado por GustaKingGusta", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
    }
}
