package com.boostofsound.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
fun PresetsScreen(
    state: UiState,
    onSelectPreset: (EqPreset) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text("PRESETS", style = MaterialTheme.typography.labelSmall, color = Brass)
        Spacer(Modifier.height(6.dp))
        Text("Pick a vibe", style = MaterialTheme.typography.headlineLarge, color = Cream)
        Text(
            "Designed to stay clean under boost",
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted
        )
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(BuiltInPresets.ALL.filter { it.id != "custom" }) { preset ->
                val selected = state.prefs.presetId == preset.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (selected) Brush.linearGradient(listOf(Color(0xFF3D2E0A), Color(0xFF241C08)))
                            else Brush.linearGradient(listOf(InkCard, InkCard))
                        )
                        .border(
                            1.dp,
                            if (selected) BrassHot else Color(0xFF2E2E32),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) BrassHot else Cream
                        )
                        if (preset.id == "flat") {
                            Text("Best with boost", style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
                        }
                    }
                }
            }
        }
    }
}