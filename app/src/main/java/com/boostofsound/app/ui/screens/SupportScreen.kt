package com.boostofsound.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.boostofsound.app.R
import com.boostofsound.app.data.DonateConfig
import com.boostofsound.app.ui.theme.Brass
import com.boostofsound.app.ui.theme.BrassHot
import com.boostofsound.app.ui.theme.Cream
import com.boostofsound.app.ui.theme.CreamMuted
import com.boostofsound.app.ui.theme.InkCard

@Composable
fun SupportScreen() {
    val context = LocalContext.current
    val kofi = context.getString(R.string.donate_kofi_url)
    val paypal = context.getString(R.string.donate_paypal_url)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text("SUPPORT", style = MaterialTheme.typography.labelSmall, color = Brass)
        Spacer(Modifier.height(6.dp))
        Text("Keep Sonara free", style = MaterialTheme.typography.headlineLarge, color = Cream)
        Text(
            DonateConfig.PITCH,
            style = MaterialTheme.typography.bodyLarge,
            color = CreamMuted
        )

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF2A2110), InkCard))
                )
                .border(1.dp, Brass.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Text(
                "Sonara is free — forever",
                style = MaterialTheme.typography.titleLarge,
                color = BrassHot
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "No ads. No subscriptions. Tips are optional and go directly to development.",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMuted
            )
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { openUrl(context, kofi) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brass,
                    contentColor = Color(0xFF1A1200)
                )
            ) {
                Text("Tip on Ko-fi", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = { openUrl(context, paypal) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brass)
            ) {
                Text("Tip with PayPal", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkCard)
                .padding(18.dp)
        ) {
            Text("How to set your links", style = MaterialTheme.typography.titleMedium, color = Cream)
            Spacer(Modifier.height(8.dp))
            Text(
                "Before you share Sonara, open res/values/strings.xml and set " +
                    "donate_kofi_url and donate_paypal_url to your real pages " +
                    "(Ko-fi, PayPal.me, Buy Me a Coffee, etc.).",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamMuted
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Thank you for supporting independent audio tools.",
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted
        )
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}
