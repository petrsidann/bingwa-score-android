package com.bingwascore.app.domain.usecase

import com.bingwascore.app.data.local.Transaction
import com.bingwascore.app.data.repository.TransactionRepository
import com.bingwascore.app.domain.TransactionStatus
import javax.inject.Inject

/**
 * Stage P2F3 — Reschedule a failed/queued transaction.
 *
 * Sets the transaction status to PAUSED and records the scheduledAt timestamp.
 * A WorkManager worker will flip PAUSED → QUEUED when scheduledAt <= now and
 * engine is armed.
 */
class RescheduleTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String, scheduledAtMillis: Long) {
        val transaction = transactionRepository.getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaction not found: $transactionId")

        if (scheduledAtMillis < System.currentTimeMillis()) {
            throw IllegalArgumentException("Cannot reschedule to a past time")
        }

        val updated = transaction.copy(
            status = TransactionStatus.PAUSED.value,
            scheduledAt = scheduledAtMillis
        )
        transactionRepository.update(updated)
    }
}
