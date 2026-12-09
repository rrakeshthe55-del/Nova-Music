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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.ui.theme.Mint
import com.dhun.music.ui.theme.SurfaceTwo
import com.dhun.music.ui.theme.TextPrimary
import com.dhun.music.ui.theme.TextSecondary
import com.dhun.music.ui.theme.Violet
import com.dhun.music.vm.AccountViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vm = rememberVm<AccountViewModel> { AccountViewModel(it.graph.account) }
    val state by vm.state.collectAsStateWithLifecycle()

    var nameInput by remember(state.displayName) { mutableStateOf(state.displayName) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Account",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Device profile",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Naam sirf is device par save hota hai — koi server, koi password nahi.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("Aapka naam", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        PillButton(text = "Save name", onClick = { vm.setDisplayName(nameInput) })

        Spacer(Modifier.height(26.dp))
        Text(
            text = "Cloud sync",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Backend: ${vm.backendName()}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        if (!state.cloudAvailable) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Cloud sync abhi off hai. Isko on karne ke liye: Firebase project banayein, " +
                    "google-services.json app/ folder mein rakhein aur README ke \"Enable cloud sync\" " +
                    "steps follow karein. Jab tak ye nahi hota, library device par safe rehti hai.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else if (!state.signedIn) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Email", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text("Password (6+ characters)", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row {
                PillButton(text = "Sign in", onClick = { vm.signIn(emailInput, passwordInput) })
                Spacer(Modifier.height(0.dp))
                TextButton(onClick = { vm.signUp(emailInput, passwordInput) }) {
                    Text(text = "Create account", color = Violet)
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.email,
                style = MaterialTheme.typography.bodyMedium,
                color = Mint
            )
            Spacer(Modifier.height(10.dp))
            Row {
                PillButton(text = "Backup now", onClick = vm::syncNow)
                TextButton(onClick = vm::restore) {
                    Text(text = "Restore", color = Violet)
                }
                TextButton(onClick = vm::signOut) {
                    Text(text = "Sign out", color = TextSecondary)
                }
            }
        }

        if (state.lastSyncAt > 0L) {
            Spacer(Modifier.height(10.dp))
            val formatted = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
                .format(Date(state.lastSyncAt))
            Text(
                text = "Last sync: $formatted",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        if (state.busy) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Kaam chal raha hai…",
                style = MaterialTheme.typography.bodySmall,
                color = Violet
            )
        }

        if (state.message != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = state.message ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = if (state.signedIn) Mint else TextSecondary
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "Downloads device ke app storage mein rehte hain. Cloud sync sirf liked songs " +
                "aur playlists ka backup karta hai.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(20.dp))
    }
}
