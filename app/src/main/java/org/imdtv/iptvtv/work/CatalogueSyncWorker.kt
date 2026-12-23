package org.imdtv.iptvtv.work

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import org.imdtv.iptvtv.IptvApp
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes

/** On launch and every Update playlists / media servers every hours (the shorter): re-syncs catalogues that old, then rematches their EPG links. */
class CatalogueSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    // The launch run and the periodic one may start together: one at a time, so the second finds the playlists fresh.
    override suspend fun doWork(): Result = running.withLock {
        work()
    }

    private suspend fun work(): Result {
        val c = (applicationContext as IptvApp).container
        var failed = false
        var synced = false
        // The launch worker can run before the UI has registered its built-in playlist.
        try {
            c.providerRepository.ensureGoatedPlaylist()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
            Log.w(TAG, "GOATED playlist registration failed", e)
        }
        // 30 min early still counts: the periodic run may start a little before the period is up.
        val s = c.settings.settings.first()
        // #182: a switched-off playlist keeps its settings but isn't updated until it's switched back on.
        for (p in c.db.providerDao().all().filter { it.enabled }) {
            val maxAge = if (p.type.mediaServer && s.serverUpdateOnStart && inputData.getBoolean(LAUNCH, false)) kotlin.time.Duration.ZERO
                else (if (p.type.mediaServer) s.serverUpdateHours else s.playlistUpdateHours).hours - 30.minutes
            runCatching { c.providerRepository.syncIfStale(p.id, maxAge) }
                .onSuccess { if (it != null) { c.epgMatcher.rematch(p.id); synced = true } }
                .onFailure { failed = true; Log.w(TAG, "Catalogue sync failed for provider ${p.id}", it) }
        }
        if (synced && c.settings.settings.first().epgUpdateOnPlaylistChange) EpgRefreshWorker.runNow(applicationContext, automatic = true)
        return if (failed) Result.retry() else Result.success()
    }

    companion object {
        const val TAG = "IptvSync"
        private val running = kotlinx.coroutines.sync.Mutex()
        private const val LAUNCH = "launch"

        /** UPDATE keeps the period's timing but applies a changed interval. */
        fun schedule(context: Context, hours: Int) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "catalogue-sync-periodic", androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                androidx.work.PeriodicWorkRequestBuilder<CatalogueSyncWorker>(hours.toLong(), java.util.concurrent.TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build(),
            )
        }

        fun runOnLaunch(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "catalogue-sync", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<CatalogueSyncWorker>().setInputData(androidx.work.workDataOf(LAUNCH to true))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build(),
            )
        }
    }
}
