package com.bestbidder.domain.wallet

import java.time.Instant
import java.util.UUID

/**
 * Puja ganadora de un usuario en una subasta aún en curso: su importe ya está descontado
 * del saldo disponible y permanece retenido hasta que la subasta termine o sea superada.
 */
data class HeldBid(
    val auctionId: UUID,
    val cardName: String,
    val cardImage: String,
    val amount: Double,
    val endsAt: Instant,
)
