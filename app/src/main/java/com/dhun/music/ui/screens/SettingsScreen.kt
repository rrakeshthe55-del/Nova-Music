package com.dhun.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.theme.Mint
import com.dhun.music.ui.theme.TextPrimary
import com.dhun.music.ui.theme.TextSecondary
import com.dhun.music.ui.theme.Violet
import com.dhun.music.vm.SettingsViewModel

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Jamendo Client ID",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Free client id banayein devportal.jamendo.com par (Register > Create app), " +
                    "phir yahan paste karein. Isi id se app songs stream karta hai.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.clientId,
                onValueChange = vm::onClientIdChange,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Paste client id", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            PillButton(text = "Save & test", onClick = vm::save)

            if (state.saved) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Client ID kaam kar rahi hai. Tracks load ho rahe hain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mint
                )
            }
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.error ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = "Credits",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Music by independent artists, streamed from Jamendo under Creative Commons " +
                    "licences. Lyrics from LRCLIB. Jamendo ke terms ke mutabik artist ka naam " +
                    "hamesha dikhaya jaata hai.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Dhun 1.0 · library device par hi save hoti hai",
                style = MaterialTheme.typography.labelSmall,
                color = Violet
            )
        }
    }
}
