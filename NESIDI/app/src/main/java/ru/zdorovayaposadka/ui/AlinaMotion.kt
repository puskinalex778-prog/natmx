package ru.zdorovayaposadka.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.zdorovayaposadka.HealthyApp
import ru.zdorovayaposadka.R
import ru.zdorovayaposadka.data.Exercise
import ru.zdorovayaposadka.data.Preferences
import kotlin.math.*

internal val animatedAlinaExercises = setOf("neck_tilt", "shoulder_roll", "stand_reach")
@Composable internal fun motionIsReduced(): Boolean {
    val context = LocalContext.current
    val prefs by (context.applicationContext as HealthyApp).repository.preferences.collectAsStateWithLifecycle(initialValue = Preferences())
    return prefs.reduceMotion || Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
@Composable internal fun teachingIsVisible(): Boolean {
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return visible
}
/** Continuous loop, no animation controls. Stops only with workout/background/reduced motion. */
@Composable internal fun loopPhase(active: Boolean, periodSeconds: Float = 8f): Float {
    val visible = teachingIsVisible()
    val reduced = motionIsReduced()
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, visible, reduced, periodSeconds) {
        if (reduced) phase = 0f
        if (active && visible && !reduced) {
            var last = 0L
            while (true) withFrameNanos { now ->
                if (last != 0L) phase = (phase + ((now - last).coerceAtMost(100_000_000L) / 1_000_000_000f) / periodSeconds) % 1f
                last = now
            }
        }
    }
    return phase
}

@Composable fun AlinaExerciseDemo(exercise: Exercise, modifier: Modifier = Modifier, active: Boolean = true) {
    val animated = exercise.id in animatedAlinaExercises
    val phase = loopPhase(active && animated)
    val standing = exercise.id == "stand_reach"
    val head = ImageBitmap.imageResource(R.drawable.rig_seat_head)
    val body = ImageBitmap.imageResource(if (standing) R.drawable.rig_stand_body else if (exercise.id == "neck_tilt") R.drawable.rig_seat_nohead else R.drawable.rig_seat_body)
    val leftArm = ImageBitmap.imageResource(if (standing) R.drawable.rig_stand_left else R.drawable.rig_seat_left)
    val rightArm = ImageBitmap.imageResource(if (standing) R.drawable.rig_stand_right else R.drawable.rig_seat_right)
    val reduced = motionIsReduced()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (animated) {
            Canvas(Modifier.semantics { contentDescription = "Алина показывает упражнение: ${exercise.title}. Плавное повторение движения." }.fillMaxWidth().height(290.dp).clip(RoundedCornerShape(20.dp)).background(Color.White)) {
                val factor = min(size.width / 512f, size.height / 640f)
                val left = (size.width - 512f * factor) / 2f
                withTransform({ translate(left, 0f); scale(factor, factor, Offset.Zero) }) { drawAlina(exercise.id, phase, head, body, leftArm, rightArm) }
            }
        } else Image(painterResource(exerciseArtwork(exercise.id)), "Алина: ${exercise.title}", Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(20.dp)).background(Color.White), contentScale = ContentScale.Fit)
        Text(if (animated && !reduced) "Алина показывает · движение по кругу" else "Алина · схема упражнения", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text(if (animated) "Повторяй в комфортном темпе, без боли. Амплитуда на схеме условная. При остеопорозе и других заболеваниях движения согласует врач." else "Положение показано условно. Полную последовательность движения смотри в инструкции ниже.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (reduced) Text("Анимации отключены настройкой «Меньше анимаций» или системой.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Cut-out rig retains the actual illustrated Alina, rather than a stick-figure replacement. */
private fun DrawScope.drawAlina(id: String, phase: Float, head: ImageBitmap, body: ImageBitmap, leftArm: ImageBitmap, rightArm: ImageBitmap) {
    val t = phase*2f*PI.toFloat()
    val reach = (1f-cos(t))/2f
    val standing = id == "stand_reach"
    fun DrawScope.sprite(image: ImageBitmap) { drawImage(image, dstOffset=IntOffset.Zero, dstSize=IntSize(512,600)) }
    withTransform({ scale(.90f,.90f,Offset(256f,320f)); translate(if (standing) -38f else 0f,20f) }) {
        if (standing) {
            drawCircle(Color(0xFFF2C7A5),9f,Offset(244f,158f))
            drawCircle(Color(0xFFF2C7A5),9f,Offset(346f,158f))
        }
        sprite(body)
        if (standing) {
            rotate(reach*150f,Offset(244f,158f)) { sprite(leftArm) }
            rotate(-reach*150f,Offset(346f,158f)) { sprite(rightArm) }
        } else {
            if (id == "shoulder_roll") {
                val shift = sin(t)*3f
                withTransform({ translate(-cos(t)*1.5f,shift) }) { sprite(leftArm) }
                withTransform({ translate(cos(t)*1.5f,shift) }) { sprite(rightArm) }
            }
            rotate(if (id == "neck_tilt") sin(t)*8f else 0f, Offset(256f,183f)) { sprite(head) }
        }
    }
}
