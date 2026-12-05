package dev.cloudly.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.settings.ClockStyle
import dev.cloudly.launcher.settings.FavoriteFolder
import dev.cloudly.launcher.settings.FontChoice
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.settings.SettingsRepository

private val sheetColor = Color(0xFF111113)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextSheet(
    entry: AppEntry,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    settingsRepository: SettingsRepository,
    onDismiss: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var renaming by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var folderDialog by remember { mutableStateOf(false) }
    val favoriteIndex = settings.favoriteKeys.indexOf(entry.key)
    val isFavorite = favoriteIndex >= 0
    val folderOfEntry = settings.folders.firstOrNull { entry.key in it.keys }

    fun update(block: (LauncherSettings) -> LauncherSettings) {
        settingsRepository.save(block(settings))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    entry = entry,
                    repository = repository,
                    iconCache = iconCache,
                    size = 42.dp,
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
                        text = folderOfEntry?.let { "Pasta: ${it.name}" } ?: entry.packageName,
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SheetAction(
                icon = Icons.Rounded.Star,
                title = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
            ) {
                update {
                    it.copy(
                        favoriteKeys = if (isFavorite) it.favoriteKeys - entry.key
                        else it.favoriteKeys + entry.key
                    )
                }
                onDismiss()
            }
            if (isFavorite && settings.favoriteKeys.size > 1) {
                Row {
                    if (favoriteIndex > 0) {
                        SheetAction(
                            icon = Icons.Rounded.KeyboardArrowUp,
                            title = "Mover para cima",
                            compact = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            update { s ->
                                s.copy(favoriteKeys = s.favoriteKeys.toMutableList().apply {
                                    add(favoriteIndex - 1, removeAt(favoriteIndex))
                                })
                            }
                            onDismiss()
                        }
                    }
                    if (favoriteIndex < settings.favoriteKeys.lastIndex) {
                        SheetAction(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            title = "Mover para baixo",
                            compact = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            update { s ->
                                s.copy(favoriteKeys = s.favoriteKeys.toMutableList().apply {
                                    add(favoriteIndex + 1, removeAt(favoriteIndex))
                                })
                            }
                            onDismiss()
                        }
                    }
                }
            }
            SheetAction(icon = Icons.Rounded.Edit, title = "Renomear aplicativo") {
                renameText = settings.customLabels[entry.key] ?: entry.label
                renaming = true
            }
            SheetAction(icon = Icons.Rounded.Add, title = "Adicionar à pasta") {
                folderDialog = true
            }
            SheetAction(icon = Icons.Rounded.Info, title = "Informações do aplicativo") {
                openAppInfo(context, entry)
                onDismiss()
            }
            SheetAction(icon = Icons.Rounded.Lock, title = "Ocultar aplicativo") {
                update { s ->
                    s.copy(
                        hiddenApps = s.hiddenApps + entry.key,
                        favoriteKeys = s.favoriteKeys - entry.key,
                        folders = s.folders.map { f -> f.copy(keys = f.keys - entry.key) },
                    )
                }
                onDismiss()
            }
            if (!entry.isSystem) {
                SheetAction(
                    icon = Icons.Rounded.Delete,
                    title = "Desinstalar",
                    danger = true,
                ) {
                    uninstall(context, entry)
                    onDismiss()
                }
            }
        }
    }

    if (renaming) {
        Dialog(onDismissRequest = { renaming = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF111113)) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        "Renomear ${entry.label}",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { renaming = false }) { Text("Cancelar") }
                        TextButton(onClick = {
                            val labels = settings.customLabels.toMutableMap()
                            if (renameText.isBlank() || renameText.trim() == entry.label) {
                                labels.remove(entry.key)
                            } else {
                                labels[entry.key] = renameText.trim()
                            }
                            update { it.copy(customLabels = labels) }
                            renaming = false
                        }) { Text("Salvar") }
                    }
                }
            }
        }
    }

    if (folderDialog) {
        AddToFolderDialog(
            currentFolder = folderOfEntry?.name,
            folders = settings.folders.map { it.name },
            onAdd = { name ->
                update { s ->
                    val existing = s.folders.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    val folders = if (existing == null) {
                        s.folders + FavoriteFolder(name = name, keys = listOf(entry.key))
                    } else {
                        s.folders.map {
                            if (it.name == existing.name) it.copy(keys = (it.keys + entry.key).distinct())
                            else it
                        }
                    }
                    s.copy(
                        folders = folders,
                        favoriteKeys = if (entry.key in s.favoriteKeys) s.favoriteKeys
                        else s.favoriteKeys + entry.key,
                    )
                }
                folderDialog = false
            },
            onRemove = {
                update { s -> s.copy(folders = s.folders.map { it.copy(keys = it.keys - entry.key) }) }
                folderDialog = false
            },
            onDismiss = { folderDialog = false },
        )
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    title: String,
    danger: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .bouncyPress(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (compact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (danger) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            color = if (danger) Color(0xFFFF6B6B) else Color.White,
            fontSize = if (compact) 13.sp else 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockCustomizeSheet(
    settings: LauncherSettings,
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenColor: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Personalizar Relógio", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            SettingsChoice("Estilo do relógio", ClockStyle.entries, settings.clockStyle, "", { it.label }) {
                update { s -> s.copy(clockStyle = it) }
            }
            SettingsSlider("Tamanho", settings.clockSizeSp, 44f..96f, "", { "${it.toInt()}sp" }) {
                update { s -> s.copy(clockSizeSp = it) }
            }
            SettingsColorRow("Cor do relógio e data", Color(settings.clockColorArgb.toInt()), "") {
                onOpenColor()
            }
            SettingsChoice("Fonte", FontChoice.entries, settings.clockFont, "", { it.label }) {
                update { s -> s.copy(clockFont = it) }
            }
            SettingsToggle("Mostrar data", settings.showDate, "") { value ->
                update { s -> s.copy(showDate = value) }
            }
            SettingsToggle("Mostrar bateria", settings.showBattery, "") { value ->
                update { s -> s.copy(showBattery = value) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeEditSheet(
    onManageFavorites: () -> Unit,
    onCustomizeClock: () -> Unit,
    onAppearance: () -> Unit,
    onWallpaper: () -> Unit,
    onAddWidget: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Editar Tela Inicial", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            SheetAction(icon = Icons.Rounded.Star, title = "Gerenciar Favoritos e Posição") {
                onDismiss()
                onManageFavorites()
            }
            SheetAction(icon = Icons.Rounded.Edit, title = "Personalizar Relógio") {
                onDismiss()
                onCustomizeClock()
            }
            SheetAction(icon = Icons.Rounded.Settings, title = "Aparência, Fontes e Cores") {
                onDismiss()
                onAppearance()
            }
            SheetAction(icon = Icons.Rounded.Info, title = "Papel de Parede do Sistema") {
                onDismiss()
                onWallpaper()
            }
            SheetAction(icon = MiniIcons.Widgets, title = "Adicionar Widget") {
                onDismiss()
                onAddWidget()
            }
        }
    }
}

@Composable
fun FolderPopup(
    folder: FavoriteFolder,
    entries: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    onLaunch: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFF0C0C0C)) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    folder.name,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${entries.size} apps",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    entries.forEach { entry ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onLaunch(entry)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(
                                entry = entry,
                                repository = repository,
                                iconCache = iconCache,
                                size = 38.dp,
                                iconPack = settings.iconPackPackage,
                                themedIcons = settings.themedIcons,
                                iconShape = settings.iconShape,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = settings.customLabels[entry.key] ?: entry.label,
                                color = Color.White,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Fechar")
                }
            }
        }
    }
}

@Composable
private fun AddToFolderDialog(
    currentFolder: String?,
    folders: List<String>,
    onAdd: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = sheetColor) {
            Column(Modifier.padding(20.dp)) {
                Text("Adicionar à pasta", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                folders.forEach { name ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAdd(name) }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            name,
                            color = Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (name == currentFolder) {
                            Text("✓", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (currentFolder != null) {
                    TextButton(onClick = onRemove) {
                        Text("Remover da pasta", color = Color(0xFFFF6B6B))
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Nova pasta") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = { if (newName.isNotBlank()) onAdd(newName.trim()) },
                    ) { Text("Criar e adicionar") }
                }
            }
        }
    }
}

private fun openAppInfo(context: Context, entry: AppEntry) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${entry.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun uninstall(context: Context, entry: AppEntry) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:${entry.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
