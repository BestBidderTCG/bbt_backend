package com.bestbidder.usecase.wallet

import com.bestbidder.domain.wallet.HeldBalance
import com.bestbidder.usecase.port.BidRepository
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID

/**
 * Dinero retenido de un usuario: suma de sus pujas ganadoras en subastas en curso.
 * Ese importe ya está descontado del saldo disponible.
 */
@Service
class GetHeldBalanceUseCase(
    private val bidRepository: BidRepository,
) {
    fun execute(
        userId: UUID,
        now: Instant = Instant.now(),
    ): HeldBalance {
        val bids = bidRepository.findHeldBidsByUser(userId, now)
        return HeldBalance(total = bids.sumOf { it.amount }, bids = bids)
    }
}
