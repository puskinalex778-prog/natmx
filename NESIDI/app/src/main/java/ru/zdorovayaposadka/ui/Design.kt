package ru.zdorovayaposadka.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.zdorovayaposadka.data.Exercise

val Pine = Color(0xFF087F7B)
val Emerald = Color(0xFF098579)
val Mint = Color(0xFFE8F5F1)
val TextDark = Color(0xFF173B32)
val Muted = Color(0xFF536C65)
val Coral = Color(0xFFE85B55)
val Cream = Color(0xFFFFFAEE)
val Sky = Color(0xFFE7F3F9)

private val light = lightColorScheme(primary = Pine, onPrimary = Color.White, secondary = Emerald, background = Color(0xFFF0F8F7), surface = Color.White, onSurface = TextDark, onBackground = TextDark, error = Coral)
private val dark = darkColorScheme(primary = Color(0xFF86DAB5), onPrimary = Color(0xFF073F31), secondary = Color(0xFF58C79A), background = Color(0xFF101D19), surface = Color(0xFF192A24), onSurface = Color(0xFFE6F5EC), onBackground = Color(0xFFE6F5EC), error = Color(0xFFFF9A94))

@Composable fun HealthyTheme(darkMode: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkMode) dark else light, typography = Typography(
        headlineLarge = androidx.compose.ui.text.TextStyle(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
        headlineMedium = androidx.compose.ui.text.TextStyle(fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
        titleLarge = androidx.compose.ui.text.TextStyle(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleMedium = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        bodyMedium = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    ), content = content)
}

@Composable fun SurfaceCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(18.dp), content = content)
}

@Composable fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.height(54.dp), shape = RoundedCornerShape(17.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable fun SectionHeading(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) Text(action, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onAction))
    }
}

@Composable fun Tag(text: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(Modifier.clip(CircleShape).background(bg).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 10.dp)) { Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}

@Composable fun ProgressRing(progress: Float, modifier: Modifier = Modifier, center: @Composable () -> Unit) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "progress")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            drawArc(Color(0xFFDDEEE5), -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Emerald, -90f, animated * 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        center()
    }
}

/** Static local artwork: the exercise instructions remain the source of movement guidance. */
@Composable fun ExerciseArt(exercise: Exercise, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(exerciseArtwork(exercise.id)),
        contentDescription = "Иллюстрация: ${exercise.title}",
        modifier = modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFF4EFE5)),
        contentScale = ContentScale.Fit
    )
}

@Composable fun ExerciseListItem(exercise: Exercise, onClick: () -> Unit) {
    SurfaceCard(Modifier.fillMaxWidth(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ExerciseArt(exercise, Modifier.size(82.dp))
            Column(Modifier.weight(1f)) {
                Text(exercise.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(exercise.description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                Spacer(Modifier.height(6.dp))
                Text("${exercise.duration} сек · ${exercise.category}", color = Emerald, style = MaterialTheme.typography.labelLarge)
            }
            Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 28.sp)
        }
    }
}
