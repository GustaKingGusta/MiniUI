package dev.cloudly.launcher.widgets

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.ui.MiniIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class WidgetProviderEntry(
    val provider: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val preview: android.graphics.Bitmap?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    hostManager: WidgetHostManager,
    settings: LauncherSettings,
    onAddWidget: (PlacedWidget) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pendingId by remember { mutableStateOf<Int?>(null) }
    var pendingProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    fun finishWidget(id: Int, provider: AppWidgetProviderInfo) {
        val height = provider.minHeight.coerceIn(80, 480).takeIf { it > 0 } ?: 160
        onAddWidget(
            PlacedWidget(
                appWidgetId = id,
                providerPackage = provider.provider.packageName,
                providerClass = provider.provider.className,
                layoutMode = settings.launcherLayoutMode.name,
                page = 0,
                spanX = settings.supernovaColumns.coerceAtLeast(2),
                spanY = 2,
                heightDp = height,
            )
        )
        pendingId = null
        pendingProvider = null
        onDismiss()
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val id = pendingId ?: return@rememberLauncherForActivityResult
        val provider = pendingProvider ?: return@rememberLauncherForActivityResult
        finishWidget(id, provider)
    }

    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingId
        val provider = pendingProvider
        if (id == null || provider == null) return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            val configure = hostManager.configureIntent(id, provider)
            if (configure != null) {
                configureLauncher.launch(configure)
            } else {
                finishWidget(id, provider)
            }
        } else {
            hostManager.remove(id)
            pendingId = null
            pendingProvider = null
        }
    }

    val providers by produceState(initialValue = emptyList<WidgetProviderEntry>()) {
        value = withContext(Dispatchers.IO) {
            hostManager.providers().mapNotNull { provider ->
                runCatching {
                    val packageManager = context.packageManager
                    WidgetProviderEntry(
                        provider = provider,
                        label = provider.loadLabel(packageManager).toString(),
                        appLabel = runCatching {
                            packageManager.getApplicationLabel(
                                packageManager.getApplicationInfo(provider.provider.packageName, 0)
                            ).toString()
                        }.getOrDefault(provider.provider.packageName),
                        preview = runCatching {
                            val drawable = provider.loadPreviewImage(context, 0) ?: return@runCatching null
                            (drawable as? android.graphics.Bitmap) ?: drawable.toBitmap(96, 96)
                        }.getOrNull(),
                    )
                }.getOrNull()
            }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111113),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Adicionar widget", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                "Widgets nativos do Android, fixados no MiniUI.",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                var lastApp: String? = null
                providers.forEach { entry ->
                    if (entry.appLabel != lastApp) {
                        lastApp = entry.appLabel
                        item(key = "header-${entry.provider.provider}") {
                            Text(
                                entry.appLabel,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                            )
                        }
                    }
                    item(key = "${entry.provider.provider}-${entry.label}") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    val id = hostManager.allocateId()
                                    pendingId = id
                                    pendingProvider = entry.provider
                                    if (hostManager.bindIfAllowed(id, entry.provider)) {
                                        val configure = hostManager.configureIntent(id, entry.provider)
                                        if (configure != null) {
                                            configureLauncher.launch(configure)
                                        } else {
                                            finishWidget(id, entry.provider)
                                        }
                                    } else {
                                        bindLauncher.launch(hostManager.bindIntent(id, entry.provider))
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (entry.preview != null) {
                                Image(
                                    bitmap = entry.preview.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            } else {
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.07f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        MiniIcons.Widgets,
                                        null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.label,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${entry.provider.minWidth}×${entry.provider.minHeight}dp",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
