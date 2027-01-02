
package com.ultratv.premium

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class PlaylistRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {

        val playlists = PlaylistStore.loadPlaylists(applicationContext)
            .filter { it.enabled }

        if (playlists.isEmpty()) {
            return Result.success()
        }

        return try {
            val allChannels = withContext(Dispatchers.IO) {
                val collected = mutableListOf<TvChannel>()

                for (playlist in playlists) {
                    try {
                        val channels = PlaylistRepository.fetch(playlist.url)
                        collected.addAll(channels)
                    } catch (_: Exception) {
                        // Continua con le altre playlist
                    }
                }

                collected.distinctBy { it.url }
            }

            if (allChannels.isEmpty()) {
                Result.retry()
            } else {
                val channels = PlaylistStore.preserveFavorites(
                    applicationContext,
                    allChannels
                )

                PlaylistStore.saveChannels(
                    applicationContext,
                    channels
                )

                Result.success()
            }

        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {

        private const val WORK_NAME = "ultratv-daily-playlist-refresh"

        fun schedule(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<PlaylistRefreshWorker>(
                    24,
                    TimeUnit.HOURS
                ).build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context)
                .cancelUniqueWork(WORK_NAME)
        }
    }
}
