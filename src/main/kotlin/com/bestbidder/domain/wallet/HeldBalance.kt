package com.bestbidder.domain.wallet

data class HeldBalance(
    val total: Double,
    val bids: List<HeldBid>,
)
