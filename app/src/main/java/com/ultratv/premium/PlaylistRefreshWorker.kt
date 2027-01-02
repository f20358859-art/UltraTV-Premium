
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
        val source = PlaylistStore.playlistUrl(applicationContext)
            ?: return Result.success()

        return try {
            val updated = withContext(Dispatchers.IO) {
                PlaylistRepository.fetch(source)
            }

            if (updated.isEmpty()) {
                Result.retry()
            } else {
                val channels = PlaylistStore.preserveFavorites(
                    applicationContext,
                    updated
                )
                PlaylistStore.saveChannels(applicationContext, channels)
                Result.success()
            }
        } catch (e: Exception) {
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

