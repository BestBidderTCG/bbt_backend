package com.bestbidder.usecase.wallet

import com.bestbidder.domain.wallet.HeldBid
import com.bestbidder.usecase.port.BidRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.Instant
import java.util.UUID

class GetHeldBalanceUseCaseTest {
    private val bidRepository: BidRepository = mock(BidRepository::class.java)
    private val useCase = GetHeldBalanceUseCase(bidRepository)

    private val userId = UUID.randomUUID()
    private val now = Instant.now()

    private fun heldBid(amount: Double) =
        HeldBid(
            auctionId = UUID.randomUUID(),
            cardName = "Mewtwo",
            cardImage = "mewtwo.png",
            amount = amount,
            endsAt = now.plusSeconds(3600),
        )

    @Test
    fun `should sum the amounts of the user's winning bids in active auctions`() {
        val bids = listOf(heldBid(4.0), heldBid(10.5))
        `when`(bidRepository.findHeldBidsByUser(userId, now)).thenReturn(bids)

        val held = useCase.execute(userId, now)

        assertEquals(14.5, held.total)
        assertEquals(bids, held.bids)
    }

    @Test
    fun `should return zero when the user holds nothing`() {
        `when`(bidRepository.findHeldBidsByUser(userId, now)).thenReturn(emptyList())

        val held = useCase.execute(userId, now)

        assertEquals(0.0, held.total)
        assertTrue(held.bids.isEmpty())
    }
}
