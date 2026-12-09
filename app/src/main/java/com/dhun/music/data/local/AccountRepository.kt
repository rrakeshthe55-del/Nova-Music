package com.dhun.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhun.music.data.sync.SyncBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class AccountState(
    val displayName: String = "",
    val email: String = "",
    val signedIn: Boolean = false,
    val cloudAvailable: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val lastSyncAt: Long = 0L
)

private val Context.accountDataStore by preferencesDataStore(name = "dhun_account")

/**
 * A device profile (name only) always exists. Cloud sign-in is optional and only
 * works when a sync backend is configured.
 */
class AccountRepository(
    private val context: Context,
    private val library: LibraryRepository,
    private val sync: SyncBackend,
    private val scope: CoroutineScope
) {

    private val nameKey = stringPreferencesKey("display_name")
    private val emailKey = stringPreferencesKey("email")
    private val lastSyncKey = longPreferencesKey("last_sync")

    private val _state = MutableStateFlow(
        AccountState(
            cloudAvailable = sync.available,
            email = sync.currentEmail().orEmpty(),
            signedIn = sync.currentEmail() != null
        )
    )
    val state: StateFlow<AccountState> = _state.asStateFlow()

    init {
        scope.launch {
            context.accountDataStore.data.collectLatest { prefs ->
                _state.value = _state.value.copy(
                    displayName = prefs[nameKey].orEmpty(),
                    email = prefs[emailKey] ?: _state.value.email,
                    lastSyncAt = prefs[lastSyncKey] ?: 0L
                )
            }
        }
    }

    fun backendName(): String = sync.backendName

    fun setDisplayName(name: String) {
        val cleaned = name.trim()
        scope.launch {
            context.accountDataStore.edit { it[nameKey] = cleaned }
        }
        _state.value = _state.value.copy(displayName = cleaned, message = null)
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _state.value = _state.value.copy(message = "Email daalein aur password kam se kam 6 characters ka ho.")
            return
        }
        scope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            sync.signIn(email, password)
                .onSuccess { uid ->
                    context.accountDataStore.edit { it[emailKey] = email.trim() }
                    _state.value = _state.value.copy(
                        busy = false,
                        signedIn = true,
                        email = email.trim(),
                        message = "Sign in ho gaya. Ab library cloud par backup kar sakte hain."
                    )
                    // first backup right after sign-in
                    sync.upload(library.state.value)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        busy = false,
                        message = error.message ?: "Sign in fail ho gaya."
                    )
                }
        }
    }

    fun signUp(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _state.value = _state.value.copy(message = "Email daalein aur password kam se kam 6 characters ka ho.")
            return
        }
        scope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            sync.signUp(email, password)
                .onSuccess {
                    context.accountDataStore.edit { it[emailKey] = email.trim() }
                    _state.value = _state.value.copy(
                        busy = false,
                        signedIn = true,
                        email = email.trim(),
                        message = "Account ban gaya aur library cloud par save ho gayi."
                    )
                    sync.upload(library.state.value)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        busy = false,
                        message = error.message ?: "Account nahi bana."
                    )
                }
        }
    }

    fun signOut() {
        sync.signOut()
        _state.value = _state.value.copy(signedIn = false, message = "Sign out ho gaya. Library device par safe hai.")
    }

    fun syncNow() {
        scope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            sync.upload(library.state.value)
                .onSuccess {
                    val now = System.currentTimeMillis()
                    context.accountDataStore.edit { it[lastSyncKey] = now }
                    _state.value = _state.value.copy(
                        busy = false,
                        lastSyncAt = now,
                        message = "Library cloud par backup ho gayi."
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        busy = false,
                        message = error.message ?: "Backup fail ho gaya."
                    )
                }
        }
    }

    fun restore() {
        scope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            sync.download()
                .onSuccess { remote ->
                    if (remote == null) {
                        _state.value = _state.value.copy(
                            busy = false,
                            message = "Cloud par abhi koi backup nahi mila."
                        )
                    } else {
                        library.replaceAll(remote)
                        val now = System.currentTimeMillis()
                        context.accountDataStore.edit { it[lastSyncKey] = now }
                        _state.value = _state.value.copy(
                            busy = false,
                            lastSyncAt = now,
                            message = "Backup restore ho gaya: ${remote.liked.size} liked songs, ${remote.playlists.size} playlists."
                        )
                    }
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        busy = false,
                        message = error.message ?: "Restore fail ho gaya."
                    )
                }
        }
    }
}
