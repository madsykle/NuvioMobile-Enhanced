package com.nuvio.app.features.serializd

import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.tmdb.TmdbService
import com.nuvio.app.features.tracking.*
import com.nuvio.app.features.watchprogress.*
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

internal interface SerializdAuthPersistence {
    fun read(profileId: Int): String?
    fun write(profileId: Int, value: String?)
    fun clear()
}
internal expect object PlatformSerializdAuthPersistence : SerializdAuthPersistence {
    override fun read(profileId: Int): String?
    override fun write(profileId: Int, value: String?)
    override fun clear()
}

data class SerializdAccountUiState(
    val isConnected: Boolean = false,
    val email: String? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
    val pendingCount: Int = 0,
)

@Serializable
internal data class SerializdPendingEpisode(val id: String, val season: Int, val episode: Int, val attempts: Int = 0, val nextAttemptMs: Long = 0) {
    val key: String get() = "$id:$season:$episode"
}
@Serializable
internal data class SerializdStoredAccount(
    val token: String? = null,
    val email: String? = null,
    val pending: List<SerializdPendingEpisode> = emptyList(),
    val sent: List<String> = emptyList(),
)

object SerializdTracker : TrackingAuthProvider {
    private val lock = SynchronizedObject()
    private val worker = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val api = SerializdApi()
    private val flushMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var profile = -1
    private var generation = 0L
    private var stored = SerializdStoredAccount()
    private val connected = MutableStateFlow(false)
    override val isAuthenticated = connected.asStateFlow()
    override val accountGeneration: Long get() = synchronized(lock) { generation }
    override val descriptor = TrackingProviderDescriptor(TrackingProviderId.SERIALIZD, "Serializd",
        setOf(TrackingCapability.AUTHENTICATION, TrackingCapability.WATCHED_WRITE))
    val account = SerializdAccountController()

    fun register() {
        if (TrackingProviderRegistry.authProvider(providerId) === this) return
        ensureLoaded()
        TrackingProviderRegistry.register(this)
        WatchProgressRepository.completionSink = WatchProgressCompletionSink(::enqueue)
        worker.launch { while (isActive) { flush(); delay(60_000) } }
    }
    override fun ensureLoaded() = synchronized(lock) {
        val active = ProfileRepository.activeProfileId
        if (profile != active) {
            stored = PlatformSerializdAuthPersistence.read(active)?.let {
                runCatching { json.decodeFromString(SerializdStoredAccount.serializer(), it) }.getOrNull()
            } ?: SerializdStoredAccount()
            profile = active; generation++
            publish()
        }
    }
    override fun onProfileChanged() { ensureLoaded() }
    override fun clearLocalState() = synchronized(lock) {
        PlatformSerializdAuthPersistence.clear(); stored = SerializdStoredAccount(); generation++; publish()
    }
    override fun removeStoredProfile(profileId: Int) = synchronized(lock) {
        PlatformSerializdAuthPersistence.write(profileId, null)
        if (profile == profileId) { stored = SerializdStoredAccount(); generation++; publish() }
    }
    private fun save(value: SerializdStoredAccount) {
        PlatformSerializdAuthPersistence.write(profile, json.encodeToString(SerializdStoredAccount.serializer(), value))
        stored = value; publish()
    }
    private fun publish(error: String? = null, busy: Boolean = false) {
        connected.value = !stored.token.isNullOrBlank()
        account.mutableState.value = SerializdAccountUiState(connected.value, stored.email, busy, error, stored.pending.size)
    }
    private fun enqueue(profileId: Int, entry: WatchProgressEntry) = synchronized(lock) {
        ensureLoaded()
        val owner = if (profile == profileId) stored else PlatformSerializdAuthPersistence.read(profileId)?.let {
            runCatching { json.decodeFromString(SerializdStoredAccount.serializer(), it) }.getOrNull()
        } ?: return@synchronized
        if (owner.token == null) return@synchronized
        val item = SerializdPendingEpisode(entry.parentMetaId, entry.seasonNumber ?: return@synchronized,
            entry.episodeNumber ?: return@synchronized)
        if (item.key !in owner.sent && owner.pending.none { it.key == item.key }) {
            val next = owner.copy(pending = owner.pending + item)
            if (profile == profileId) save(next)
            else PlatformSerializdAuthPersistence.write(profileId, json.encodeToString(SerializdStoredAccount.serializer(), next))
        }
    }
    private suspend fun flush() = flushMutex.withLock {
        ensureLoaded()
        val snapshot = synchronized(lock) { Triple(profile, generation, stored) }
        val token = snapshot.third.token ?: return@withLock
        for (item in snapshot.third.pending) {
            if (item.attempts >= 5 || item.nextAttemptMs > Clock.System.now().toEpochMilliseconds()) continue
            try {
                val showId = TmdbService.ensureTmdbId(item.id, "tv")?.toLongOrNull()
                    ?: error("Series mapping unavailable")
                fun checkAccount() = synchronized(lock) {
                    ensureLoaded()
                    if (profile != snapshot.first || generation != snapshot.second) throw CancellationException("Serializd account changed")
                }
                checkAccount()
                api.markWatched(token, showId, item.season, item.episode, ::checkAccount)
                synchronized(lock) {
                    if (profile == snapshot.first && generation == snapshot.second) {
                        save(stored.copy(pending = stored.pending.filterNot { it.key == item.key }, sent = (stored.sent + item.key).takeLast(10000)))
                    }
                }
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive()
                return@withLock
            } catch (error: Exception) {
                synchronized(lock) {
                    if (profile == snapshot.first && generation == snapshot.second) {
                        val attempts = if (error is SerializdApiException && error.status in setOf(401, 403)) 5 else item.attempts + 1
                        val retryAt = Clock.System.now().toEpochMilliseconds() + (60_000L shl attempts.coerceAtMost(5))
                        save(stored.copy(pending = stored.pending.map { if (it.key == item.key) it.copy(attempts = attempts, nextAttemptMs = retryAt) else it }))
                        publish(if (attempts >= 5) "Episode sync paused. Check your connection or sign in again, then tap Retry sync."
                            else "Episode sync pending. Retrying automatically.")
                    }
                }
            }
        }
    }
    class SerializdAccountController internal constructor() {
        internal val mutableState = MutableStateFlow(SerializdAccountUiState())
        val state = mutableState.asStateFlow()
        suspend fun signIn(email: String, password: String): Boolean {
            ensureLoaded()
            val expected = synchronized(lock) { publish(busy = true); profile to generation }
            return try {
                val response = api.request("/login", body = buildJsonObject { put("email", email.trim()); put("password", password) })
                val token = response["token"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: error("Invalid response")
                synchronized(lock) {
                    ensureLoaded()
                    if (expected != (profile to generation)) return@synchronized false
                    generation++
                    save(SerializdStoredAccount(token, email.trim()))
                    true
                }
            } catch (e: CancellationException) {
                synchronized(lock) { if (expected == (profile to generation)) publish() }
                throw e
            } catch (_: Exception) {
                synchronized(lock) { if (expected == (profile to generation)) publish("Unable to sign in to Serializd.") }; false
            }
        }
        fun retrySync() {
            synchronized(lock) {
                ensureLoaded()
                save(stored.copy(pending = stored.pending.map { it.copy(attempts = 0, nextAttemptMs = 0) }))
            }
            worker.launch { flush() }
        }
        fun disconnect() = synchronized(lock) { ensureLoaded(); generation++; save(SerializdStoredAccount()) }
    }
}
