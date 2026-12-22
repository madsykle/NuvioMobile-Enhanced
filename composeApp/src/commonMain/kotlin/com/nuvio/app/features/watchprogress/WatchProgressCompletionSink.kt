package com.nuvio.app.features.watchprogress

/** Receives a playback completion after progress was persisted. Implementations should only enqueue local work. */
fun interface WatchProgressCompletionSink {
    fun onEpisodeCompleted(profileId: Int, entry: WatchProgressEntry)
}

internal fun shouldNotifyEpisodeCompletion(
    entry: WatchProgressEntry,
    previousEntries: List<WatchProgressEntry>,
    syncRemote: Boolean,
): Boolean {
    if (!syncRemote || !entry.isCompleted) return false
    if (!entry.parentMetaType.isSeriesTypeForContinueWatching()) return false
    if (entry.contentType.equals("live", ignoreCase = true)) return false
    if (entry.parentMetaId.isBlank()) return false
    if ((entry.seasonNumber ?: -1) < 0 || (entry.episodeNumber ?: 0) <= 0) return false

    return previousEntries.none { previous ->
        previous.isEffectivelyCompleted &&
            previous.seasonNumber == entry.seasonNumber &&
            previous.episodeNumber == entry.episodeNumber &&
            (previous.resolvedProgressKey() == entry.resolvedProgressKey() ||
                previous.parentMetaId.equals(entry.parentMetaId, ignoreCase = true))
    }
}
