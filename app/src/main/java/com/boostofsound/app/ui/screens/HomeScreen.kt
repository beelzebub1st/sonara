package com.boostofsound.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boostofsound.app.audio.GainMapper
import com.boostofsound.app.ui.UiState
import com.boostofsound.app.ui.theme.Brass
import com.boostofsound.app.ui.theme.BrassDim
import com.boostofsound.app.ui.theme.BrassHot
import com.boostofsound.app.ui.theme.Cream
import com.boostofsound.app.ui.theme.CreamMuted
import com.boostofsound.app.ui.theme.Danger
import com.boostofsound.app.ui.theme.InkCard
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    state: UiState,
    onToggleBoost: (Boolean) -> Unit,
    onSelectPercent: (Int) -> Unit,
    onAcceptSafety: () -> Unit
) {
    if (!state.prefs.safetyAccepted) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = InkCard,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Brass) },
            title = { Text("Hearing safety", color = Cream) },
            text = {
                Text(
                    "Sonara uses one clean loudness path (no stacked gain). " +
                        "Drag the dial for fine control. Start gentle. Media only — not calls.",
                    color = CreamMuted
                )
            },
            confirmButton = {
                TextButton(onClick = onAcceptSafety) {
                    Text("I understand", color = Brass)
                }
            }
        )
    }

    val boosted = state.prefs.boostEnabled && state.prefs.boostPercent > 100
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = if (boosted) 0.75f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(
            text = "SONARA",
            style = MaterialTheme.typography.labelSmall,
            color = Brass,
            letterSpacing = 4.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Louder. Cleaner.",
            style = MaterialTheme.typography.headlineLarge,
            color = Cream
        )
        Text(
            text = "Drag the dial · fine-tune between presets",
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted
        )

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .aspectRatio(1f)
                .drawBehind {
                    if (boosted) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Brass.copy(alpha = 0.18f * glow),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.55f
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            BoostGauge(
                percent = state.prefs.boostPercent,
                enabled = state.prefs.boostEnabled,
                onPercentChange = { p ->
                    onSelectPercent(p)
                    if (p > 100) onToggleBoost(true)
                },
                modifier = Modifier.fillMaxSize(0.92f)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${state.prefs.boostPercent}%",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (boosted) BrassHot else Cream,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = GainMapper.formatDb(state.prefs.boostPercent),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (boosted) Brass else CreamMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.prefs.boostEnabled) "BOOST ON · DRAG TO TUNE" else "BOOST OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.prefs.boostEnabled) BrassHot else CreamMuted
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Fine slider under dial for accessibility / precise tuning
        Slider(
            value = state.prefs.boostPercent.toFloat(),
            onValueChange = {
                val p = it.toInt()
                onSelectPercent(p)
                if (p > 100) onToggleBoost(true)
            },
            valueRange = 100f..200f,
            colors = SliderDefaults.colors(
                thumbColor = Brass,
                activeTrackColor = Brass,
                inactiveTrackColor = Color(0xFF2E2E32)
            )
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkCard)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Master boost", style = MaterialTheme.typography.titleMedium, color = Cream)
                Text(
                    if (state.prefs.boostEnabled) "Clean loudness path active" else "Engage for YouTube Music",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamMuted
                )
            }
            Switch(
                checked = state.prefs.boostEnabled,
                onCheckedChange = onToggleBoost,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF1A1200),
                    checkedTrackColor = Brass,
                    uncheckedThumbColor = CreamMuted,
                    uncheckedTrackColor = Color(0xFF2A2A2E)
                )
            )
        }

        Spacer(Modifier.height(18.dp))

        Text("QUICK LEVELS", style = MaterialTheme.typography.labelSmall, color = CreamMuted)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GainMapper.BOOST_STEPS.forEach { step ->
                val selected = state.prefs.boostPercent == step
                val bg by animateColorAsState(
                    if (selected) Brass else InkCard,
                    label = "chipBg"
                )
                val fg by animateColorAsState(
                    if (selected) Color(0xFF1A1200) else Cream,
                    label = "chipFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(
                            1.dp,
                            if (selected) BrassHot else Color(0xFF2E2E32),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            onSelectPercent(step)
                            if (step > 100) onToggleBoost(true)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$step%", color = fg, style = MaterialTheme.typography.labelLarge)
                        if (step > 100) {
                            Text(
                                GainMapper.formatDb(step),
                                color = if (selected) Color(0xFF4A3200) else CreamMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF221A0A), InkCard)))
                .border(1.dp, BrassDim.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brass.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.outputLabel == "Speaker") {
                        Icons.Default.Speaker
                    } else {
                        Icons.Default.Headphones
                    },
                    contentDescription = null,
                    tint = Brass,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Output · ${state.outputLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Cream
                )
                Text(state.statusLabel, style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
                state.error?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Danger)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "YouTube Music: 100% volume → boost ON → Tone OFF → drag up. High levels stay clear via soft limiting (EZ-style).",
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted,
            textAlign = TextAlign.Start
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BoostGauge(
    percent: Int,
    enabled: Boolean,
    onPercentChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = ((percent - 100).coerceAtLeast(0)) / 100f
    val animated by animateFloatAsState(
        targetValue = if (enabled || percent > 100) progress else progress,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "gauge"
    )
    var lastSent by remember { mutableFloatStateOf(percent.toFloat()) }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDrag = { change, _ ->
                    change.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val pos = change.position
                    val dx = pos.x - center.x
                    val dy = pos.y - center.y
                    // atan2: 0 at +X, we want arc from 135° to 405° (270° sweep)
                    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                    // Convert to 0..360 with 0 at top-ish start (135°)
                    var fromStart = deg - 135.0
                    if (fromStart < 0) fromStart += 360.0
                    if (fromStart > 270.0) {
                        // Snap to nearest end outside the arc
                        fromStart = if (fromStart < 315.0) 270.0 else 0.0
                    }
                    val t = (fromStart / 270.0).coerceIn(0.0, 1.0)
                    val p = (100 + t * 100).toInt().coerceIn(100, 200)
                    if (kotlin.math.abs(p - lastSent) >= 1) {
                        lastSent = p.toFloat()
                        onPercentChange(p)
                    }
                }
            )
        }
    ) {
        val stroke = size.minDimension * 0.055f
        val radius = (size.minDimension - stroke) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val start = 135f
        val sweepMax = 270f

        drawArc(
            color = Color(0xFF2A2A2E),
            startAngle = start,
            sweepAngle = sweepMax,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2, radius * 2)
        )

        if (animated > 0f) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(BrassDim, Brass, BrassHot, Brass)
                ),
                startAngle = start,
                sweepAngle = sweepMax * animated,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2, radius * 2)
            )
        }

        // Thumb on arc
        val thumbAng = Math.toRadians((start + sweepMax * animated).toDouble())
        val tx = cx + (radius * cos(thumbAng)).toFloat()
        val ty = cy + (radius * sin(thumbAng)).toFloat()
        drawCircle(color = BrassHot, radius = stroke * 0.85f, center = Offset(tx, ty))
        drawCircle(color = Color(0xFF1A1200), radius = stroke * 0.35f, center = Offset(tx, ty))

        for (i in 0..20) {
            val t = i / 20f
            val ang = Math.toRadians((start + sweepMax * t).toDouble())
            val inner = radius - stroke * 1.1f
            val outer = radius - stroke * 0.35f
            val alpha = if (t <= animated) 0.9f else 0.25f
            drawLine(
                color = Brass.copy(alpha = alpha),
                start = Offset(cx + (inner * cos(ang)).toFloat(), cy + (inner * sin(ang)).toFloat()),
                end = Offset(cx + (outer * cos(ang)).toFloat(), cy + (outer * sin(ang)).toFloat()),
                strokeWidth = if (i % 5 == 0) 3f else 1.5f,
                cap = StrokeCap.Round
            )
        }
    }
}
