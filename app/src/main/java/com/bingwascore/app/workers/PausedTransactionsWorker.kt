package com.bingwascore.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bingwascore.app.domain.usecase.DialPausedTransactionsUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * Stage P2F3 — Periodic worker that flips PAUSED transactions to QUEUED.
 *
 * Runs every 15 minutes, checks for PAUSED transactions whose scheduledAt time
 * has arrived (scheduledAt <= now), and flips them to PENDING so they render as
 * "Queued" in the UI and get dialed by the engine.
 */
class PausedTransactionsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface PausedEntryPoint {
        fun dialPausedUseCase(): DialPausedTransactionsUseCase
    }

    override suspend fun doWork(): Result {
        return try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                PausedEntryPoint::class.java
            )
            entryPoint.dialPausedUseCase().invoke()
            Timber.i("PausedTransactionsWorker flipped due transactions to QUEUED")
            Result.success()
        } catch (t: Throwable) {
            Timber.e(t, "PausedTransactionsWorker failed")
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "paused_transactions_worker"

        /**
         * Enqueue a periodic work request that runs every 15 minutes.
         * Uses minimum interval allowed by WorkManager (15 min).
         */
        fun enqueue(context: Context) {
            val workRequest = PeriodicWorkRequest.Builder(
                PausedTransactionsWorker::class.java,
                15, TimeUnit.MINUTES
            )
                .addTag(WORK_NAME)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
        }

        /** Cancel the periodic work request. */
        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(WORK_NAME)
        }
    }
}
