package com.bestbidder.usecase.port

import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import java.util.UUID

interface WalletTransactionRepository {
    fun save(transaction: WalletTransaction): WalletTransaction

    fun findByUserId(userId: UUID): List<WalletTransaction>

    /**
     * Indica si ya existe un movimiento de ese tipo asociado a la entidad de referencia (p. ej. una subasta).
     */
    fun existsByReferenceIdAndType(
        referenceId: UUID,
        type: TransactionType,
    ): Boolean
}
