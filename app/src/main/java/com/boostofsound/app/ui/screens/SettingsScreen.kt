package com.boostofsound.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.boostofsound.app.audio.GainMapper
import com.boostofsound.app.ui.UiState
import com.boostofsound.app.ui.theme.Brass
import com.boostofsound.app.ui.theme.Cream
import com.boostofsound.app.ui.theme.CreamMuted
import com.boostofsound.app.ui.theme.InkCard

@Composable
fun SettingsScreen(
    state: UiState,
    onStartOnBoot: (Boolean) -> Unit,
    onMaxBoost: (Int) -> Unit,
    onClassicEngine: (Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenBattery: () -> Unit,
    batteryOptimized: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.labelSmall, color = Brass)
        Spacer(Modifier.height(6.dp))
        Text("Fine-tune Sonara", style = MaterialTheme.typography.headlineLarge, color = Cream)

        Spacer(Modifier.height(18.dp))

        SettingsCard {
            Text("YouTube Music", style = MaterialTheme.typography.titleMedium, color = Cream)
            Spacer(Modifier.height(6.dp))
            Text(
                "Play a track at 100% system volume, enable Sonara boost, then raise the level. " +
                    "Tone runs inside the same clean engine, so it is safe to use. Sonara re-applies gain when playback starts.",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMuted
            )
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text("Volume side buttons", style = MaterialTheme.typography.titleMedium, color = Cream)
            Spacer(Modifier.height(6.dp))
            Text(
                if (state.accessibilityEnabled)
                    "On — past 100% media volume, Volume Up steps Sonara boost."
                else
                    "Off — enable Sonara under Accessibility → Installed apps (Samsung: Settings → Accessibility).",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenAccessibility,
                colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = Color(0xFF1A1200)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (state.accessibilityEnabled) "Open Accessibility" else "Enable volume keys")
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text("Battery (Samsung)", style = MaterialTheme.typography.titleMedium, color = Cream)
            Spacer(Modifier.height(6.dp))
            Text(
                if (batteryOptimized)
                    "Unrestricted — boost can stay alive in the background."
                else
                    "Allow unrestricted battery so One UI doesn’t kill Sonara while you listen.",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenBattery,
                colors = ButtonDefaults.buttonColors(containerColor = InkCard, contentColor = Brass),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Battery optimization")
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Start on boot", style = MaterialTheme.typography.titleMedium, color = Cream)
                    Text("Restore after reboot", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
                }
                Switch(
                    checked = state.prefs.startOnBoot,
                    onCheckedChange = onStartOnBoot,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A1200),
                        checkedTrackColor = Brass
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text(
                "Max boost cap · ${state.prefs.maxBoostPercent}%",
                style = MaterialTheme.typography.titleMedium,
                color = Cream
            )
            Text("Limits side-button ceiling", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
            Slider(
                value = state.prefs.maxBoostPercent.toFloat(),
                onValueChange = { onMaxBoost(GainMapper.clampPercent(it.toInt())) },
                valueRange = 100f..200f,
                steps = 3,
                colors = SliderDefaults.colors(
                    thumbColor = Brass,
                    activeTrackColor = Brass,
                    inactiveTrackColor = Color(0xFF2E2E32)
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Classic engine", style = MaterialTheme.typography.titleMedium, color = Cream)
                    Text(
                        "Use only if boost has no effect on your phone. " +
                            "The default Dynamics engine is cleaner. Now: ${state.engineLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreamMuted
                    )
                }
                Switch(
                    checked = state.prefs.classicEngine,
                    onCheckedChange = onClassicEngine,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A1200),
                        checkedTrackColor = Brass
                    )
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Sonara v1.8 · Free forever", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkCard)
            .padding(16.dp)
    ) {
        content()
    }
}
