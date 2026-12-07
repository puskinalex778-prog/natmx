package ru.zdorovayaposadka.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.zdorovayaposadka.R

/** Explicit resource mapping: no reflection and no network requests at runtime. */
internal fun exerciseArtwork(id: String): Int = when (id) {
    "neck_turn" -> R.drawable.ex_neck_turn
    "neck_tilt" -> R.drawable.ex_neck_tilt
    "shoulder_roll" -> R.drawable.ex_shoulder_roll
    "chest_open" -> R.drawable.ex_chest_open
    "seated_twist" -> R.drawable.ex_seated_twist
    "back_extend" -> R.drawable.ex_back_extend
    "pelvis_tilt" -> R.drawable.ex_pelvis_tilt
    "wrist_circle" -> R.drawable.ex_wrist_circle
    "finger_open" -> R.drawable.ex_finger_open
    "ankle_circle" -> R.drawable.ex_ankle_circle
    "walk" -> R.drawable.ex_walk
    "stand_reach" -> R.drawable.ex_stand_reach
    else -> R.drawable.hero_stretch
}

internal fun programArtwork(id: String): Int = exerciseArtwork(when (id) {
    "neck" -> "neck_turn"
    "back" -> "chest_open"
    "joints" -> "finger_open"
    "bone" -> "walk"
    else -> "stand_reach"
})

@Composable internal fun AnatomyImageCard(
    title: String,
    resource: Int,
    description: String,
    credit: String,
    imageHeight: Int = 390
) {
    var expanded by remember { mutableStateOf(false) }
    SurfaceCard(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Image(
            painterResource(resource), description,
            Modifier.fillMaxWidth().height(imageHeight.dp)
                .clip(RoundedCornerShape(16.dp)).background(Color.White)
                .clickable(onClickLabel = "Увеличить изображение") { expanded = true }
                .padding(8.dp),
            contentScale = ContentScale.Fit
        )
        TextButton(onClick = { expanded = true }) { Text("Увеличить схему") }
        Text(credit, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    if (expanded) ArtworkZoomDialog(resource, title, description) { expanded = false }
}

@Composable private fun ArtworkZoomDialog(resource: Int, title: String, description: String, onDismiss: () -> Unit) {
    var scale by remember(resource) { mutableFloatStateOf(1f) }
    var offset by remember(resource) { mutableStateOf(Offset.Zero) }
    val transform = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 4f)
        offset = if (scale <= 1f) Offset.Zero else offset + pan
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().fillMaxHeight(.94f).padding(12.dp), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Закрыть схему") }
                }
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().background(Color.White).transformable(transform)) {
                    Image(painterResource(resource), description, Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale; scaleY = scale
                        translationX = offset.x; translationY = offset.y
                    }, contentScale = ContentScale.Fit)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { scale = (scale - .5f).coerceAtLeast(1f); offset = Offset.Zero }) { Text("−") }
                    TextButton(onClick = { scale = 1f; offset = Offset.Zero }) { Text("Сброс") }
                    TextButton(onClick = { scale = (scale + .5f).coerceAtMost(4f) }) { Text("+") }
                }
                Text("Масштабируйте двумя пальцами или кнопками. Перемещайте увеличенную схему.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
