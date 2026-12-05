package dev.cloudly.launcher.arcade

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.cloudly.launcher.audio.LocalSoundEngine
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.ui.chromaticBorderSweep
import dev.cloudly.launcher.ui.orionGamerStretch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class RomFile(val name: String, val uri: Uri)

data class EmulatorOption(val packageName: String, val label: String)

private val EMULATOR_PACKAGES = listOf(
    "com.retroarch",
    "com.retroarch.aarch64",
    "org.dolphinemu.dolphinemu",
    "org.ppsspp.ppsspp",
    "com.github.stenzek.duckstation",
    "xyz.aethersx2.android",
    "org.citra.citra_emu",
    "com.dsemu.drastic",
    "com.swordfish.lemuroid",
)

private val ROM_EXTENSIONS = setOf(
    "iso", "chd", "nsp", "xci", "gba", "nds", "3ds", "psp", "z64", "smc", "bin", "zip",
)

private val GAME_BUTTONS = listOf(
    "A" to KeyEvent.KEYCODE_BUTTON_A,
    "B" to KeyEvent.KEYCODE_BUTTON_B,
    "X" to KeyEvent.KEYCODE_BUTTON_X,
    "Y" to KeyEvent.KEYCODE_BUTTON_Y,
    "L1" to KeyEvent.KEYCODE_BUTTON_L1,
    "R1" to KeyEvent.KEYCODE_BUTTON_R1,
    "L2" to KeyEvent.KEYCODE_BUTTON_L2,
    "R2" to KeyEvent.KEYCODE_BUTTON_R2,
    "Start" to KeyEvent.KEYCODE_BUTTON_START,
    "Select" to KeyEvent.KEYCODE_BUTTON_SELECT,
    "▲" to KeyEvent.KEYCODE_DPAD_UP,
    "▼" to KeyEvent.KEYCODE_DPAD_DOWN,
    "◀" to KeyEvent.KEYCODE_DPAD_LEFT,
    "▶" to KeyEvent.KEYCODE_DPAD_RIGHT,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ArcadeScreen(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val sound = LocalSoundEngine.current
    var focused by remember { mutableIntStateOf(0) }
    var arcadeSettingsOpen by remember { mutableStateOf(false) }
    var testerOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val games = remember(apps, settings.arcadePinnedGames) {
        apps.filter {
            it.category == ApplicationInfo.CATEGORY_GAME || it.key in settings.arcadePinnedGames
        }
    }
    val emulators by produceState(initialValue = emptyList<EmulatorOption>()) {
        value = withContext(Dispatchers.IO) { detectEmulators(context) }
    }
    val roms by produceState(initialValue = emptyList<RomFile>(), settings.arcadeRomTreeUri) {
        val raw = settings.arcadeRomTreeUri ?: return@produceState
        value = withContext(Dispatchers.IO) { listRoms(context, Uri.parse(raw)) }
    }
    val romPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onUpdate { it.copy(arcadeRomTreeUri = uri.toString()) }
        }
    }

    fun launchGame(entry: AppEntry) {
        sound?.playArcadeBlip()
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(entry.packageName, entry.activityName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            )
        }
    }

    fun openRom(rom: RomFile) {
        sound?.playArcadeBlip()
        val mime = if (rom.name.endsWith(".zip", true)) "application/zip" else "application/octet-stream"
        val base = Intent(Intent.ACTION_VIEW)
            .setDataAndType(rom.uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        val emulator = settings.arcadePreferredEmulator
        val intent = if (emulator != null) Intent(base).setPackage(emulator) else base
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(rom.uri, "*/*")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(testerOpen) { if (!testerOpen) focusRequester.requestFocus() }

    BackHandler {
        when {
            testerOpen -> testerOpen = false
            arcadeSettingsOpen -> arcadeSettingsOpen = false
            else -> onClose()
        }
    }

    val pressedKeys = remember { mutableStateMapOf<Int, Boolean>() }
    val axes = remember { mutableStateMapOf<Int, Float>() }
    var padName by remember { mutableStateOf<String?>(null) }
    var lastAxisMove by remember { mutableStateOf(0L) }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A0D), Color(0xFF141420), Color(0xFF0A0A0D))
                )
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (testerOpen) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (games.isNotEmpty()) {
                            focused = (focused + 1).coerceAtMost(games.lastIndex)
                            sound?.playArcadeBlip()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (games.isNotEmpty()) {
                            focused = (focused - 1).coerceAtLeast(0)
                            sound?.playArcadeBlip()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> {
                        games.getOrNull(focused)?.let { launchGame(it) }
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> {
                        if (arcadeSettingsOpen) arcadeSettingsOpen = false else onClose()
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> {
                        arcadeSettingsOpen = true
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_Y -> {
                        testerOpen = true
                        true
                    }
                    else -> false
                }
            }
            .pointerInteropFilter { event ->
                if (testerOpen) return@pointerInteropFilter false
                val source = event.source
                if (source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK &&
                    source and InputDevice.SOURCE_GAMEPAD != InputDevice.SOURCE_GAMEPAD
                ) {
                    return@pointerInteropFilter false
                }
                if (event.action == MotionEvent.ACTION_MOVE && games.isNotEmpty()) {
                    val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                    val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                    val stickY = event.getAxisValue(MotionEvent.AXIS_Y)
                    val stickX = event.getAxisValue(MotionEvent.AXIS_X)
                    val nowMs = android.os.SystemClock.uptimeMillis()
                    if (nowMs - lastAxisMove > 220) {
                        val direction = when {
                            hatY < -0.5f || stickY < -0.6f -> -1
                            hatY > 0.5f || stickY > 0.6f -> 1
                            hatX < -0.5f || stickX < -0.6f -> -1
                            hatX > 0.5f || stickX > 0.6f -> 1
                            else -> 0
                        }
                        if (direction != 0) {
                            focused = (focused + direction).coerceIn(0, games.lastIndex)
                            sound?.playArcadeBlip()
                            lastAxisMove = nowMs
                        }
                    }
                }
                true
            }
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "MiniUI Arcade",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "GAMEDECK",
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (settings.arcadeHorizontalMode) "HORIZONTAL" else "VERTICAL",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable {
                            sound?.playPop()
                            onUpdate { it.copy(arcadeHorizontalMode = !it.arcadeHorizontalMode) }
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Spacer(Modifier.width(6.dp))
                ArcadeIconButton("⚙", onClick = {
                    sound?.playPop()
                    arcadeSettingsOpen = true
                })
                ArcadeIconButton("✕", onClick = onClose)
            }
            Spacer(Modifier.height(8.dp))
            if (settings.arcadeShowHud) {
                ArcadeHardwareMonitorBar()
                Spacer(Modifier.height(8.dp))
            }
            if (games.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Nenhum jogo encontrado. Fixe um app como jogo nas configurações do Arcade.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                    )
                }
            } else if (settings.arcadeHorizontalMode) {
                val listState = rememberLazyListState()
                LaunchedEffect(focused) {
                    runCatching { listState.animateScrollToItem(focused.coerceAtLeast(0)) }
                }
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(games, key = { it.key }) { entry ->
                        val index = games.indexOf(entry)
                        GameDeckCard(
                            entry = entry,
                            repository = repository,
                            iconCache = iconCache,
                            settings = settings,
                            focused = index == focused,
                            onClick = {
                                focused = index
                                launchGame(entry)
                            },
                        )
                    }
                }
            } else {
                val gridState = rememberLazyGridState()
                LaunchedEffect(focused) {
                    runCatching { gridState.animateScrollToItem(focused.coerceAtLeast(0)) }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    state = gridState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(games, key = { it.key }) { entry ->
                        val index = games.indexOf(entry)
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (index == focused) androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .clickable {
                                    focused = index
                                    launchGame(entry)
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppIcon(
                                entry = entry,
                                repository = repository,
                                iconCache = iconCache,
                                size = 44.dp,
                                iconPack = settings.iconPackPackage,
                                themedIcons = settings.themedIcons,
                                iconShape = settings.iconShape,
                            )
                            Text(
                                text = settings.customLabels[entry.key] ?: entry.label,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            )
                        }
                    }
                }
            }
            if (roms.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "ROMs (${roms.size})",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyRow(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(roms, key = { it.uri.toString() }) { rom ->
                        Text(
                            rom.name,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.07f))
                                .clickable { openRom(rom) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
        if (testerOpen) {
            GamepadTester(
                pressedKeys = pressedKeys,
                axes = axes,
                deviceName = padName,
                onDevice = { padName = it },
                onClose = { testerOpen = false },
            )
        }
    }

    if (arcadeSettingsOpen) {
        ArcadeSettingsDialog(
            settings = settings,
            apps = apps,
            emulators = emulators,
            onUpdate = onUpdate,
            onPickRoms = { romPicker.launch(null) },
            onOpenTester = {
                arcadeSettingsOpen = false
                testerOpen = true
            },
            onDismiss = { arcadeSettingsOpen = false },
        )
    }
}

@Composable
private fun GameDeckCard(
    entry: AppEntry,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    focused: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(150.dp)
            .orionGamerStretch()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    if (focused) {
                        listOf(androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), Color(0xFF15151C))
                    } else {
                        listOf(Color.White.copy(alpha = 0.07f), Color(0xFF101014))
                    }
                )
            )
            .chromaticBorderSweep(active = focused, cornerRadius = 26.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(
            entry = entry,
            repository = repository,
            iconCache = iconCache,
            size = 78.dp,
            iconPack = settings.iconPackPackage,
            themedIcons = settings.themedIcons,
            iconShape = settings.iconShape,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            settings.customLabels[entry.key] ?: entry.label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "JOGAR ▸",
            color = if (focused) androidx.compose.material3.MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ArcadeIconButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(start = 6.dp)
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}


@Composable
private fun ArcadeSettingsDialog(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    emulators: List<EmulatorOption>,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onPickRoms: () -> Unit,
    onOpenTester: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF2111113))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
                .heightIn(max = 560.dp),
        ) {
            Text("Configurações do Arcade", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            ArcadeSettingRow("Layout horizontal (console)") {
                Switch(
                    checked = settings.arcadeHorizontalMode,
                    onCheckedChange = { value -> onUpdate { it.copy(arcadeHorizontalMode = value) } },
                )
            }
            ArcadeSettingRow("HUD de hardware") {
                Switch(
                    checked = settings.arcadeShowHud,
                    onCheckedChange = { value -> onUpdate { it.copy(arcadeShowHud = value) } },
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Pasta de ROMs (SAF)",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
            )
            Text(
                settings.arcadeRomTreeUri ?: "Nenhuma pasta selecionada",
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onPickRoms) { Text("Escolher pasta de ROMs") }
            if (emulators.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Emulador padrão",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(null to "Perguntar sempre").plus(emulators.map { it.packageName to it.label })
                        .forEach { (pkg, label) ->
                            val selected = settings.arcadePreferredEmulator == pkg
                            Text(
                                label,
                                color = if (selected) Color.Black else Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) androidx.compose.material3.MaterialTheme.colorScheme.primary
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .clickable {
                                        onUpdate { it.copy(arcadePreferredEmulator = pkg) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                }
            } else {
                Text(
                    "Nenhum emulador detectado",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Fixar apps como jogos",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
            )
            Column(
                Modifier
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                apps.take(60).forEach { entry ->
                    val pinned = entry.key in settings.arcadePinnedGames
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdate {
                                    it.copy(
                                        arcadePinnedGames = if (pinned) it.arcadePinnedGames - entry.key
                                        else it.arcadePinnedGames + entry.key
                                    )
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            entry.label,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (pinned) "★" else "☆",
                            color = if (pinned) androidx.compose.material3.MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.3f),
                            fontSize = 16.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Testador de Gamepad",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenTester)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
                Text(
                    "Fechar",
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ArcadeSettingRow(title: String, control: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        control()
    }
}

private fun detectEmulators(context: Context): List<EmulatorOption> =
    EMULATOR_PACKAGES.mapNotNull { pkg ->
        runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            EmulatorOption(pkg, context.packageManager.getApplicationLabel(info).toString())
        }.getOrNull()
    }.distinctBy { it.packageName }

private fun listRoms(context: Context, treeUri: Uri): List<RomFile> {
    return runCatching {
        val tree = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        val result = mutableListOf<RomFile>()
        context.contentResolver.query(
            tree,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val name = cursor.getString(1) ?: continue
                val extension = name.substringAfterLast('.', "").lowercase()
                if (extension in ROM_EXTENSIONS) {
                    result += RomFile(name, DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
                }
            }
        }
        result.sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())
}
