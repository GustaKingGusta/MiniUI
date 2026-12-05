package dev.cloudly.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cloudly.launcher.media.NowPlaying

@Composable
fun MediaPill(
    nowPlaying: NowPlaying?,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (nowPlaying == null) return
    val context = LocalContext.current
    fun openMusicApp() {
        runCatching {
            context.packageManager.getLaunchIntentForPackage(nowPlaying.packageName)?.let {
                it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        }
    }
    val barColor = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.4f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)),
    ) {
        Row(
            Modifier
                .pointerInput(nowPlaying.packageName) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, delta -> total += delta },
                        onDragEnd = {
                            when {
                                total > 64.dp.toPx() -> onPrevious()
                                total < -64.dp.toPx() -> onNext()
                            }
                            total = 0f
                        },
                    )
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            nowPlaying.artwork?.let { artwork ->
                Image(
                    bitmap = artwork.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = ::openMusicApp)
            ) {
                Text(
                    text = nowPlaying.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                nowPlaying.artist?.let { artist ->
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            PillIconButton(onClick = onToggle) {
                if (nowPlaying.isPlaying) {
                    drawRect(
                        Color.White,
                        topLeft = Offset(size.width * 0.18f, 0f),
                        size = Size(size.width * 0.22f, size.height),
                    )
                    drawRect(
                        Color.White,
                        topLeft = Offset(size.width * 0.6f, 0f),
                        size = Size(size.width * 0.22f, size.height),
                    )
                } else {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, Color.White)
                }
            }
            Spacer(Modifier.width(4.dp))
            PillIconButton(onClick = onNext) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.7f, size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, Color.White)
                drawRect(
                    Color.White,
                    topLeft = Offset(size.width * 0.78f, 0f),
                    size = Size(size.width * 0.18f, size.height),
                )
            }
        }
        if (nowPlaying.progress > 0f) {
            Canvas(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = barColor,
                    size = Size(size.width * nowPlaying.progress, size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
private fun PillIconButton(
    onClick: () -> Unit,
    content: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp), onDraw = content)
    }
}
