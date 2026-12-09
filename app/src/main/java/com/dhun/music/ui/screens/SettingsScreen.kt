package com.dhun.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape as CircleShapeAlias
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.theme.NovaAccents
import com.dhun.music.ui.theme.NovaOrange
import com.dhun.music.ui.theme.NovaVisualMode
import com.dhun.music.ui.theme.Success
import com.dhun.music.vm.SettingsViewModel

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var translatorInput by remember(state.translatorUrl) { mutableStateOf(state.translatorUrl) }
    var listenBrainzInput by remember(state.listenBrainzToken) {
        mutableStateOf(state.listenBrainzToken)
    }
    var lastFmKeyInput by remember(state.lastFmApiKey) { mutableStateOf(state.lastFmApiKey) }
    var lastFmSecretInput by remember(state.lastFmSecret) { mutableStateOf(state.lastFmSecret) }
    var lastFmSessionInput by remember(state.lastFmSession) { mutableStateOf(state.lastFmSession) }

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
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("System", state.themeMode == "system") { vm.setThemeMode("system") }
                ThemeChip("Light", state.themeMode == "light") { vm.setThemeMode("light") }
                ThemeChip("Dark", state.themeMode == "dark") { vm.setThemeMode("dark") }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Visual mode",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovaVisualMode.entries.forEach { mode ->
                    ThemeChip(mode.label, state.visualMode == mode.id) { vm.setVisualMode(mode.id) }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Player layout",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("Minimal", state.playerLayout == "minimal") { vm.setPlayerLayout("minimal") }
                ThemeChip("Classic", state.playerLayout == "classic") { vm.setPlayerLayout("classic") }
                ThemeChip("Immersive", state.playerLayout == "immersive") { vm.setPlayerLayout("immersive") }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Crossfade",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.crossfadeSeconds}s fade-out / fade-in",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.crossfadeEnabled,
                    onCheckedChange = { vm.setCrossfade(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            if (state.crossfadeEnabled) {
                Slider(
                    value = state.crossfadeSeconds.toFloat(),
                    onValueChange = { vm.setCrossfadeSeconds(it.toInt()) },
                    valueRange = 0f..12f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Streaming quality",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Wi-Fi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("Data saver", state.wifiQuality == "low") { vm.setWifiQuality("low") }
                ThemeChip("Balanced", state.wifiQuality == "normal") { vm.setWifiQuality("normal") }
                ThemeChip("High", state.wifiQuality == "high") { vm.setWifiQuality("high") }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Mobile data",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("Data saver", state.mobileQuality == "low") { vm.setMobileQuality("low") }
                ThemeChip("Balanced", state.mobileQuality == "normal") { vm.setMobileQuality("normal") }
                ThemeChip("High", state.mobileQuality == "high") { vm.setMobileQuality("high") }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Buffer size (aglay play par lagu)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("Small", state.bufferSize == "small") { vm.setBufferSize("small") }
                ThemeChip("Medium", state.bufferSize == "medium") { vm.setBufferSize("medium") }
                ThemeChip("Large", state.bufferSize == "large") { vm.setBufferSize("large") }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Playback retries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2, 3).forEach { limit ->
                    ThemeChip("$limit", state.retryLimit == limit) { vm.setRetryLimit(limit) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Network timeout (aglay start par)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { seconds ->
                    ThemeChip("${seconds}s", state.networkTimeoutSec == seconds) {
                        vm.setNetworkTimeout(seconds)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Accent colour",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NovaAccents.forEach { accent ->
                    Box(
                        modifier = Modifier
                            .size(if (state.accentId == accent.id) 36.dp else 30.dp)
                            .clip(CircleShapeAlias)
                            .background(accent.color)
                            .clickable { vm.setAccent(accent.id) }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Blur intensity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${state.blurPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = state.blurPercent.toFloat(),
                onValueChange = { vm.setBlurPercent(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Skip silence",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Gaane ke beech ka khaali hissa chhod dein",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.skipSilence,
                    onCheckedChange = { vm.setSkipSilence(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(Modifier.height(20.dp))
            SettingsLink(title = "Music sources", subtitle = "Enable, order aur test karein", onClick = onOpenSources)
            Spacer(Modifier.height(8.dp))
            SettingsLink(title = "Developer diagnostics", subtitle = "Provider calls, timings, errors", onClick = onOpenDeveloper)
            Spacer(Modifier.height(8.dp))
            SettingsLink(title = "Backup & restore", subtitle = "Liked songs, playlists, settings", onClick = onOpenBackup)
            Spacer(Modifier.height(8.dp))
            SettingsLink(title = "Storage & cache", subtitle = "Kitni jagah, cache clear", onClick = onOpenStorage)

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Scrobbling",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ListenBrainz + Last.fm (aapki keys)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.scrobbleEnabled,
                    onCheckedChange = { vm.setScrobbleEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = listenBrainzInput,
                onValueChange = { listenBrainzInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("ListenBrainz user token") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(text = "Save token", onClick = { vm.setListenBrainzToken(listenBrainzInput) })
                PillButton(text = "Test", filled = false, onClick = { vm.testListenBrainz() })
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = lastFmKeyInput,
                onValueChange = { lastFmKeyInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("Last.fm API key") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = lastFmSecretInput,
                onValueChange = { lastFmSecretInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("Last.fm shared secret") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = lastFmSessionInput,
                onValueChange = { lastFmSessionInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("Last.fm session key") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            PillButton(
                text = "Save Last.fm",
                onClick = {
                    vm.setLastFmCredentials(lastFmKeyInput, lastFmSecretInput, lastFmSessionInput)
                }
            )
            if (state.scrobbleMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.scrobbleMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Download quality",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Jahan provider quality param deta hai wahan apply hota hai (Jamendo, Subsonic); baaki sources jaisa stream hota hai waisa hi download hoga.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("low" to "Data saver", "normal" to "Balanced", "high" to "High").forEach { option ->
                    ThemeChip(option.second, state.downloadQuality == option.first) {
                        vm.setDownloadQuality(option.first)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Lyrics translation",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Apna LibreTranslate server URL daalein. Koi key app mein nahi hai; URL khaali ho to translation band rehti hai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = translatorInput,
                onValueChange = { translatorInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("https://translate.example.com") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            PillButton(text = "Save server", onClick = { vm.setTranslatorUrl(translatorInput) })
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Translate to",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("hi" to "Hindi", "en" to "English", "bn" to "Bengali").forEach { option ->
                    ThemeChip(option.second, state.translationTarget == option.first) {
                        vm.setTranslationTarget(option.first)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ta" to "Tamil", "es" to "Spanish", "fr" to "French").forEach { option ->
                    ThemeChip(option.second, state.translationTarget == option.first) {
                        vm.setTranslationTarget(option.first)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Download auto-cleanup",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Purane downloads app start par delete ho jayenge",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Off", 7 to "7 days", 30 to "30 days", 90 to "90 days").forEach { option ->
                    ThemeChip(option.second, state.downloadCleanupDays == option.first) {
                        vm.setDownloadCleanupDays(option.first)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenEqualizer)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Equalizer & audio quality",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(26.dp))
            Text(
                text = "Jamendo Client ID",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Free client id banayein devportal.jamendo.com par (Register > Create app), " +
                    "phir yahan paste karein. Isi id se app songs stream karta hai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.clientId,
                onValueChange = vm::onClientIdChange,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = { Text("Paste client id") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            PillButton(text = "Save & test", onClick = vm::save)

            if (state.saved) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Client ID kaam kar rahi hai. Tracks load ho rahe hain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Success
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
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Music by independent artists, streamed from Jamendo under Creative Commons " +
                    "licences. Lyrics from LRCLIB. Artist ka naam hamesha dikhaya jaata hai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Nova 1.2 · library device par hi save hoti hai",
                style = MaterialTheme.typography.labelSmall,
                color = NovaOrange
            )
        }
    }
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) NovaOrange else MaterialTheme.colorScheme.surface,
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun SettingsLink(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "Open",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
