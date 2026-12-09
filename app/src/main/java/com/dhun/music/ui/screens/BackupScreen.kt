package com.dhun.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.vm.BackupViewModel

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vm = rememberVm<BackupViewModel> { BackupViewModel(it.graph.backup, it) }
    val state by vm.state.collectAsStateWithLifecycle()

    val createLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.export(uri) }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.import(uri) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Backup & restore",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ek JSON file mein sab kuch",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                text = "Backup mein aata hai: liked songs, playlists, theme, accent, visual mode, " +
                    "player layout, blur aur skip-silence setting.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Downloads aur audio files backup mein nahi aate — wo device par rehte hain.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))
            PillButton(
                text = "Export backup",
                onClick = { createLauncher.launch(vm.defaultFileName()) }
            )
            Spacer(Modifier.height(10.dp))
            PillButton(
                text = "Restore from file",
                filled = false,
                onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
            )

            Spacer(Modifier.height(16.dp))
            if (state.busy) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            if (state.message != null) {
                Text(
                    text = state.message ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Restore purani library ko replace karta hai. Pehle export kar lein agar " +
                    "current library rakhni hai.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
