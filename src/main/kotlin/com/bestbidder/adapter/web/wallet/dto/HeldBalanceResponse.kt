package com.bestbidder.adapter.web.wallet.dto

import com.bestbidder.domain.wallet.HeldBalance
import com.bestbidder.domain.wallet.HeldBid
import java.time.Instant
import java.util.UUID

data class HeldBidResponse(
    val auctionId: UUID,
    val cardName: String,
    val cardImage: String,
    val amount: Double,
    val endsAt: Instant,
) {
    companion object {
        fun fromDomain(bid: HeldBid) =
            HeldBidResponse(
                auctionId = bid.auctionId,
                cardName = bid.cardName,
                cardImage = bid.cardImage,
                amount = bid.amount,
                endsAt = bid.endsAt,
            )
    }
}

data class HeldBalanceResponse(
    val total: Double,
    val bids: List<HeldBidResponse>,
) {
    companion object {
        fun fromDomain(held: HeldBalance) =
            HeldBalanceResponse(
                total = held.total,
                bids = held.bids.map { HeldBidResponse.fromDomain(it) },
            )
    }
}
