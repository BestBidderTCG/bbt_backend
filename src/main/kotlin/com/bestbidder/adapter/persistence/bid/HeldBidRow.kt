package com.bestbidder.adapter.persistence.bid

import com.bestbidder.domain.wallet.HeldBid
import java.time.Instant
import java.util.UUID

data class HeldBidRow(
    val auctionId: UUID,
    val cardName: String,
    val cardImage: String,
    val amount: Double,
    val endsAt: Instant,
) {
    fun toDomain() =
        HeldBid(
            auctionId = auctionId,
            cardName = cardName,
            cardImage = cardImage,
            amount = amount,
            endsAt = endsAt,
        )
}
