package com.aurorafairbanks.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aurorafairbanks.app.ui.components.AuroraSky
import com.aurorafairbanks.app.ui.components.ChanceRing
import com.aurorafairbanks.app.ui.components.SectionLabel
import com.aurorafairbanks.app.ui.theme.LocalPalette

@Composable
fun AlarmScreen(chance: Int, text: String, onOpenApp: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(p.bg)) {
        AuroraSky(Modifier.fillMaxSize(), intensity = 1.6f)
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SectionLabel("Strong aurora · Fairbanks", color = p.green)
            Spacer(Modifier.height(20.dp))
            ChanceRing(chance, diameter = 240.dp, caption = "right now")
            Spacer(Modifier.height(20.dp))
            Text("Go outside now", style = MaterialTheme.typography.headlineMedium, color = p.text)
            Spacer(Modifier.height(8.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = p.textDim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(36.dp))
            Button(
                onClick = onOpenApp,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.green, contentColor = Color.Black),
            ) { Text("I'm up: open the forecast") }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Dismiss", color = p.text)
            }
        }
    }
}
