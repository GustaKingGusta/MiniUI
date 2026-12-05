package dev.cloudly.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.R
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.notifications.MiniNotificationListener
import dev.cloudly.launcher.settings.LauncherSettings
import dev.cloudly.launcher.settings.SettingsRepository

@Composable
fun OnboardingScreen(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    settings: LauncherSettings,
    settingsRepository: SettingsRepository,
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf(settings.favoriteKeys) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    BackHandler(enabled = step > 0) { step-- }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
        ) {
            when (step) {
                0 -> WelcomeStep(onStart = { step = 1 })
                1 -> FavoritesStep(
                    apps = filtered,
                    allApps = apps,
                    query = query,
                    onQuery = { query = it },
                    selected = selected,
                    repository = repository,
                    iconCache = iconCache,
                    iconPack = settings.iconPackPackage,
                    onToggle = { key ->
                        selected = if (key in selected) selected - key else selected + key
                    },
                    onContinue = { step = 2 },
                )
                else -> PermissionsStep(
                    isDefaultLauncher = isDefaultLauncher,
                    notificationsGranted = MiniNotificationListener.isAccessGranted(context),
                    onRequestDefault = onRequestDefault,
                    onRequestNotifications = { MiniNotificationListener.requestAccess(context) },
                    onFinish = {
                        settingsRepository.save(
                            settings.copy(
                                onboardingCompleted = true,
                                favoriteKeys = selected.toList(),
                                favoritesInitialized = true,
                            )
                        )
                    },
                )
            }
            StepDots(step)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher),
            contentDescription = "MiniUI",
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(32.dp)),
        )
        Spacer(Modifier.height(22.dp))
        Text("MiniUI", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            "Minimalismo rápido e sem distrações",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            "Criado por GustaKingGusta",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(36.dp))
        Button(
            onClick = onStart,
            shape = RoundedCornerShape(50),
            modifier = Modifier.width(220.dp),
        ) {
            Text("Começar", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun FavoritesStep(
    apps: List<AppEntry>,
    allApps: List<AppEntry>,
    query: String,
    onQuery: (String) -> Unit,
    selected: List<String>,
    repository: AppRepository,
    iconCache: IconCache,
    iconPack: String?,
    onToggle: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        Text(
            "Escolha seus apps essenciais",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Eles ficam na Home, logo abaixo do relógio.",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        TextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Buscar app", color = Color.White.copy(alpha = 0.4f)) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.06f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(apps, key = { it.key }) { entry ->
                val checked = selected.contains(entry.key)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggle(entry.key) }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(entry, repository, iconCache, 40.dp, iconPack = iconPack)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = entry.label,
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (checked) "★" else "☆",
                        color = if (checked) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                        fontSize = 24.sp,
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E0E11), RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val entries = selected.mapNotNull { key -> allApps.firstOrNull { it.key == key } }
                if (entries.isEmpty()) {
                    Text(
                        "Nenhum selecionado ainda",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp,
                    )
                }
                entries.forEach { entry ->
                    AppIcon(entry, repository, iconCache, 30.dp, iconPack = iconPack)
                }
            }
            Spacer(Modifier.width(10.dp))
            Button(onClick = onContinue, shape = RoundedCornerShape(50)) {
                Text(
                    "Continuar (${selected.size} selecionados)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionsStep(
    isDefaultLauncher: Boolean,
    notificationsGranted: Boolean,
    onRequestDefault: () -> Unit,
    onRequestNotifications: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Ative o MiniUI",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Dois toques e ele vira a sua tela inicial.",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(20.dp))
        PermissionCard(
            title = "Definir MiniUI como Launcher Padrão",
            subtitle = if (isDefaultLauncher) "Já está ativo" else "Toque para escolher o MiniUI",
            active = isDefaultLauncher,
            onClick = onRequestDefault,
        )
        Spacer(Modifier.height(10.dp))
        PermissionCard(
            title = "Ativar Notificações e Player de Mídia",
            subtitle = if (notificationsGranted) "Permissão concedida" else "Opcional, mas melhora a experiência",
            active = notificationsGranted,
            onClick = onRequestNotifications,
        )
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onFinish,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text(
                "Entrar no MiniUI",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E0E11))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else Color(0xFFFFB74D))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (index == step) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == step) MaterialTheme.colorScheme.primary
                        else Color.White.copy(alpha = 0.25f)
                    )
            )
        }
    }
}
