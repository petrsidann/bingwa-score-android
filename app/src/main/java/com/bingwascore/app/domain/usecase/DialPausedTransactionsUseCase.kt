package com.bingwascore.app.domain.usecase

import com.bingwascore.app.data.local.Transaction
import com.bingwascore.app.data.repository.TransactionRepository
import com.bingwascore.app.domain.TransactionStatus
import com.bingwascore.app.domain.engine.TransactionPipeline
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Stage P2F3 — Flip PAUSED transactions to QUEUED when their scheduled time arrives.
 *
 * Called by a periodic WorkManager worker. Fetches all PAUSED transactions whose
 * scheduledAt <= now, updates them to PENDING (QUEUED), clears the reschedule metadata,
 * and triggers the engine to dial them if armed.
 */
class DialPausedTransactionsUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val pipeline: TransactionPipeline
) {
    suspend operator fun invoke() {
        val now = System.currentTimeMillis()
        val pausedTransactions = transactionRepository.liveTransactions.first()
            .filter { it.status == TransactionStatus.PAUSED.value && it.scheduledAt != null && it.scheduledAt!! <= now }

        pausedTransactions.forEach { tx ->
            // Flip PAUSED → PENDING (which renders as "Queued" in the UI)
            val updated = tx.copy(
                status = TransactionStatus.PENDING.value,
                scheduledAt = null,
                rescheduleMode = null
            )
            transactionRepository.update(updated)

            // Trigger the engine to dial this transaction now
            pipeline.retry(tx.id)
        }
    }
}
