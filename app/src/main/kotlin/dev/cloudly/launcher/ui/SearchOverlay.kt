package dev.cloudly.launcher.ui

import android.app.SearchManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.data.AppEntry
import dev.cloudly.launcher.data.AppIcon
import dev.cloudly.launcher.data.AppRepository
import dev.cloudly.launcher.data.IconCache
import dev.cloudly.launcher.data.normalizeForSort
import dev.cloudly.launcher.search.Calculator
import dev.cloudly.launcher.search.FuzzyMatcher
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchOverlay(
    apps: List<AppEntry>,
    repository: AppRepository,
    iconCache: IconCache,
    customLabels: Map<String, String>,
    iconPack: String? = null,
    themedIcons: Boolean = false,
    launchCounts: Map<String, Int> = emptyMap(),
    recentApps: List<String> = emptyList(),
    onLaunch: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val context = LocalContext.current
    val results = remember(query, apps, customLabels, launchCounts) {
        if (query.isBlank()) {
            emptyList()
        } else {
            apps.map { entry ->
                val label = customLabels[entry.key] ?: entry.label
                val base = FuzzyMatcher.score(query, label)
                val bonus = (launchCounts[entry.key] ?: 0).coerceAtMost(20) * 4
                entry to (if (base == Int.MIN_VALUE) base else base + bonus)
            }
                .filter { it.second > Int.MIN_VALUE }
                .sortedByDescending { it.second }
                .take(12)
                .map { it.first }
        }
    }
    val recentEntries = remember(recentApps, apps) {
        recentApps.mapNotNull { key -> apps.firstOrNull { it.key == key } }.take(5)
    }
    val calcResult = remember(query) { Calculator.evaluate(query) }
    val highlightColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                reverseLayout = true,
            ) {
                items(results, key = { it.key }) { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onLaunch(entry) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(
                            entry,
                            repository,
                            iconCache,
                            40.dp,
                            iconPack = iconPack,
                            themedIcons = themedIcons,
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = highlightMatches(
                                query = query,
                                text = customLabels[entry.key] ?: entry.label,
                                highlight = highlightColor,
                            ),
                            color = Color.White,
                            fontSize = 18.sp,
                        )
                    }
                }
                if (calcResult != null) {
                    item(key = "calc") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .clickable {
                                    clipboardScope.launch {
                                        clipboard.setClipEntry(
                                            ClipEntry(ClipData.newPlainText("resultado", calcResult))
                                        )
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = MiniIcons.Calculator,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "$query =",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                )
                                Text(
                                    text = calcResult,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                )
                            }
                            Text(
                                "copiar",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
                if (query.isBlank() && recentEntries.isNotEmpty()) {
                    item(key = "recents") {
                        Text(
                            "Recentes",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            recentEntries.forEach { entry ->
                                Column(
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onLaunch(entry) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AppIcon(
                                        entry,
                                        repository,
                                        iconCache,
                                        44.dp,
                                        iconPack = iconPack,
                                        themedIcons = themedIcons,
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = customLabels[entry.key] ?: entry.label,
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(56.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
            if (query.isNotBlank() && results.size < 3) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickChip("Buscar na Web") { launchWebSearch(context, query) }
                    QuickChip("Play Store") { launchPlayStore(context, query) }
                }
            }
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text("Buscar apps", color = Color.White.copy(alpha = 0.4f))
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp, color = Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let(onLaunch) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

private fun highlightMatches(query: String, text: String, highlight: Color): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val target = normalizeForSort(query).lowercase()
    if (target.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var matched = 0
        text.forEachIndexed { index, ch ->
            if (matched >= target.length) return@forEachIndexed
            val normalized = normalizeForSort(ch.toString()).lowercase()
            if (normalized.isNotEmpty() && normalized[0] == target[matched]) {
                addStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold), index, index + 1)
                matched++
            }
        }
    }
}

private fun launchWebSearch(context: Context, query: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_WEB_SEARCH)
                .putExtra(SearchManager.QUERY, query)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun launchPlayStore(context: Context, query: String) {
    val encoded = Uri.encode(query)
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(market) }
        .onFailure { runCatching { context.startActivity(web) } }
}
