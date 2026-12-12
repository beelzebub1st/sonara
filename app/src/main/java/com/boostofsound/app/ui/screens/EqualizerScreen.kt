package com.boostofsound.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.boostofsound.app.data.BuiltInPresets
import com.boostofsound.app.data.EqPreset
import com.boostofsound.app.ui.UiState
import com.boostofsound.app.ui.theme.Brass
import com.boostofsound.app.ui.theme.BrassHot
import com.boostofsound.app.ui.theme.Cream
import com.boostofsound.app.ui.theme.CreamMuted
import com.boostofsound.app.ui.theme.InkCard

@Composable
fun EqualizerScreen(
    state: UiState,
    onToggleEq: (Boolean) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onSelectPreset: (EqPreset) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text("TONE", style = MaterialTheme.typography.labelSmall, color = Brass)
        Spacer(Modifier.height(6.dp))
        Text("Shape the sound", style = MaterialTheme.typography.headlineLarge, color = Cream)
        Text(
            "Optional — leave off for the cleanest YouTube Music boost",
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkCard)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Tone engine", style = MaterialTheme.typography.titleMedium, color = Cream)
                Text("EQ · bass · surround", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
            }
            Switch(
                checked = state.prefs.eqEnabled,
                onCheckedChange = onToggleEq,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF1A1200),
                    checkedTrackColor = Brass
                )
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("PRESETS", style = MaterialTheme.typography.labelSmall, color = CreamMuted)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuiltInPresets.ALL.filter { it.id != "custom" }.forEach { preset ->
                val selected = state.prefs.presetId == preset.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) Brass else InkCard)
                        .border(1.dp, if (selected) BrassHot else Color(0xFF2E2E32), RoundedCornerShape(20.dp))
                        .clickable {
                            onToggleEq(true)
                            onSelectPreset(preset)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        preset.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color(0xFF1A1200) else Cream
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        val bands = state.bandLevelsDb
        val labels = state.bandLabels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1C160A), InkCard)))
                .border(1.dp, Brass.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            bands.forEachIndexed { index, value ->
                val h = ((value + 15f) / 30f).coerceIn(0.08f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .fillMaxHeight(h)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(BrassHot, Brass)))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        labels.getOrElse(index) { "${index + 1}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamMuted
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        bands.forEachIndexed { index, value ->
            val label = labels.getOrElse(index) { "Band ${index + 1}" }
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("$label Hz", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
                    Text("%+.1f dB".format(value), style = MaterialTheme.typography.labelLarge, color = Brass)
                }
                Slider(
                    value = value,
                    onValueChange = { onBandChange(index, it) },
                    valueRange = -12f..12f,
                    colors = SliderDefaults.colors(
                        thumbColor = Brass,
                        activeTrackColor = Brass,
                        inactiveTrackColor = Color(0xFF2E2E32)
                    )
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Bass", style = MaterialTheme.typography.titleMedium, color = Cream)
        Slider(
            value = state.prefs.bassBoost.toFloat(),
            onValueChange = { onBassChange(it.toInt()) },
            valueRange = 0f..1000f,
            colors = SliderDefaults.colors(
                thumbColor = Brass,
                activeTrackColor = Brass,
                inactiveTrackColor = Color(0xFF2E2E32)
            )
        )
        Text("Surround", style = MaterialTheme.typography.titleMedium, color = Cream)
        Slider(
            value = state.prefs.virtualizer.toFloat(),
            onValueChange = { onVirtualizerChange(it.toInt()) },
            valueRange = 0f..1000f,
            colors = SliderDefaults.colors(
                thumbColor = Brass,
                activeTrackColor = Brass,
                inactiveTrackColor = Color(0xFF2E2E32)
            )
        )
        Spacer(Modifier.height(24.dp))
    }
}