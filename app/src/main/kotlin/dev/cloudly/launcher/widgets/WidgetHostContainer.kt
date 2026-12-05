package dev.cloudly.launcher.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@Suppress("DEPRECATION")
@Composable
fun WidgetHostContainer(
    widget: PlacedWidget,
    hostManager: WidgetHostManager,
    widthDp: Int,
    onRemove: () -> Unit,
    onResize: (Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val providerInfo = remember(widget.appWidgetId) { hostManager.infoForId(widget.appWidgetId) }
    var editing by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        if (providerInfo == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(widget.heightDp.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Widget indisponível",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                )
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(widget.heightDp.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .pointerInput(widget.appWidgetId) {
                        detectTapGestures(onLongPress = { editing = !editing })
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        hostManager.host.createView(ctx, widget.appWidgetId, providerInfo).apply {
                            setPadding(0, 0, 0, 0)
                            updateAppWidgetSize(
                                null,
                                widthDp,
                                widget.heightDp,
                                widthDp,
                                widget.heightDp,
                            )
                        }
                    },
                    update = { view ->
                        view.updateAppWidgetSize(
                            null,
                            widthDp,
                            widget.heightDp,
                            widthDp,
                            widget.heightDp,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (editing) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE6141418))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "Redimensionar",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(24.dp)
                        .pointerInput(widget.appWidgetId, widget.heightDp) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                onResize((widget.heightDp - dragAmount / 2f).toInt().coerceIn(60, 720))
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.2f))
                    )
                }
                Text(
                    "${widget.heightDp}dp",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Rounded.KeyboardArrowUp,
                    "Mover para cima",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) { detectTapGestures(onTap = { onMoveUp() }) }
                        .padding(3.dp),
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    "Mover para baixo",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) { detectTapGestures(onTap = { onMoveDown() }) }
                        .padding(3.dp),
                )
                Icon(
                    Icons.Rounded.Close,
                    "Remover",
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) { detectTapGestures(onTap = { onRemove() }) }
                        .padding(3.dp),
                )
            }
        }
    }
}
