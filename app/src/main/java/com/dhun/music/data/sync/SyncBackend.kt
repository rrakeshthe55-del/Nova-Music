package com.dhun.music.data.sync

import android.content.Context
import com.dhun.music.data.model.LibraryState
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await

/**
 * Where a library can be backed up. The default build has no cloud configured,
 * so [LocalOnlySync] is used and every cloud action reports why it is unavailable.
 */
interface SyncBackend {
    val available: Boolean
    val backendName: String
    fun currentEmail(): String?
    suspend fun signIn(email: String, password: String): Result<String>
    suspend fun signUp(email: String, password: String): Result<String>
    fun signOut()
    suspend fun upload(library: LibraryState): Result<Unit>
    suspend fun download(): Result<LibraryState?>
}

class LocalOnlySync : SyncBackend {
    override val available: Boolean = false
    override val backendName: String = "Device only"
    override fun currentEmail(): String? = null

    private fun notConfigured(): IllegalStateException = IllegalStateException(
        "Cloud sync configure nahi hai. README ka \"Enable cloud sync\" section dekhein (Firebase project + google-services.json)."
    )

    override suspend fun signIn(email: String, password: String): Result<String> =
        Result.failure(notConfigured())

    override suspend fun signUp(email: String, password: String): Result<String> =
        Result.failure(notConfigured())

    override fun signOut() = Unit

    override suspend fun upload(library: LibraryState): Result<Unit> = Result.failure(notConfigured())

    override suspend fun download(): Result<LibraryState?> = Result.failure(notConfigured())
}

/**
 * Firebase Auth + Firestore. Only used when a Firebase app exists in the process,
 * which needs google-services.json and the google-services Gradle plugin.
 */
class FirebaseSyncBackend(private val context: Context) : SyncBackend {

    private val gson = Gson()

    override val backendName: String = "Firebase"

    override val available: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance()

    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    private fun requireSetup() {
        if (!available) throw IllegalStateException(
            "Firebase configure nahi hai. google-services.json add karke plugin lagayein (README dekhein)."
        )
    }

    override fun currentEmail(): String? =
        runCatching { auth().currentUser?.email }.getOrNull()

    override suspend fun signIn(email: String, password: String): Result<String> = runCatching {
        requireSetup()
        val result = auth().signInWithEmailAndPassword(email.trim(), password).await()
        result.user?.uid ?: throw IllegalStateException("Sign-in fail ho gaya.")
    }

    override suspend fun signUp(email: String, password: String): Result<String> = runCatching {
        requireSetup()
        val result = auth().createUserWithEmailAndPassword(email.trim(), password).await()
        result.user?.uid ?: throw IllegalStateException("Account create nahi hua.")
    }

    override fun signOut() {
        runCatching { auth().signOut() }
    }

    override suspend fun upload(library: LibraryState): Result<Unit> = runCatching {
        requireSetup()
        val user = auth().currentUser ?: throw IllegalStateException("Pehle sign in karein.")
        db().collection("libraries").document(user.uid)
            .set(
                mapOf(
                    "library" to gson.toJson(library),
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
        Unit
    }

    override suspend fun download(): Result<LibraryState?> = runCatching {
        requireSetup()
        val user = auth().currentUser ?: throw IllegalStateException("Pehle sign in karein.")
        val snapshot = db().collection("libraries").document(user.uid).get().await()
        val raw = snapshot.getString("library") ?: return@runCatching null
        gson.fromJson(raw, LibraryState::class.java)
    }
}
