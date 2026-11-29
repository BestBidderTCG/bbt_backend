package com.bestbidder.usecase.auction

import com.bestbidder.domain.auction.Auction
import com.bestbidder.domain.card.Card
import com.bestbidder.domain.card.CardState
import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import com.bestbidder.domain.wallet.exceptions.InsufficientBalanceException
import com.bestbidder.usecase.port.AuctionRepository
import com.bestbidder.usecase.port.UserRepository
import com.bestbidder.usecase.port.WalletTransactionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

class BoostAuctionUseCaseTest {
    /** Fake en memoria: evita matchers de Mockito con tipos no nulos de Kotlin. */
    private class InMemoryWalletTransactions : WalletTransactionRepository {
        val saved = mutableListOf<WalletTransaction>()

        override fun save(transaction: WalletTransaction): WalletTransaction = transaction.also { saved.add(it) }

        override fun findByUserId(userId: UUID): List<WalletTransaction> = saved.filter { it.userId == userId }

        override fun existsByReferenceIdAndType(
            referenceId: UUID,
            type: TransactionType,
        ): Boolean = saved.any { it.referenceId == referenceId && it.type == type }
    }

    private val auctionRepository: AuctionRepository = mock(AuctionRepository::class.java)
    private val userRepository: UserRepository = mock(UserRepository::class.java)
    private val wallet = InMemoryWalletTransactions()
    private val useCase = BoostAuctionUseCase(auctionRepository, userRepository, wallet)

    private val auctionId = UUID.randomUUID()
    private val creatorId = UUID.randomUUID()
    private val now = Instant.now().truncatedTo(ChronoUnit.MINUTES)

    private fun auction(startedAt: Instant = now.minus(1, ChronoUnit.HOURS)) =
        Auction(
            id = auctionId,
            creatorId = creatorId,
            creatorUsername = "paula",
            card =
                Card(
                    id = UUID.randomUUID(),
                    ownerId = creatorId,
                    name = "Mewtwo",
                    image = "mewtwo.png",
                    category = "Pokémon",
                    state = CardState.NEAR_MINT,
                ),
            minPrize = 1.0,
            startedAt = startedAt,
            durationInDays = 1,
        )

    @Test
    fun `should charge 3 euros, multiply views by 100 and record AUCTION_BOOST`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId)).thenReturn(auction())
        `when`(userRepository.deductBalance(creatorId, 3.0)).thenReturn(7.0)

        val tx = useCase.execute(auctionId, creatorId)

        verify(auctionRepository).multiplyViewCount(auctionId, 100L)
        assertEquals(TransactionType.AUCTION_BOOST, tx.type)
        assertEquals(3.0, tx.amount)
        assertEquals(7.0, tx.balanceAfter)
        assertEquals(auctionId, tx.referenceId)
        assertEquals(creatorId, tx.userId)
    }

    @Test
    fun `should not boost nor charge when balance is insufficient`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId)).thenReturn(auction())
        `when`(userRepository.deductBalance(creatorId, 3.0)).thenReturn(null)

        assertThrows(InsufficientBalanceException::class.java) { useCase.execute(auctionId, creatorId) }

        verify(auctionRepository, never()).multiplyViewCount(auctionId, 100L)
        assertTrue(wallet.saved.isEmpty())
    }

    @Test
    fun `should reject when the requester is not the creator`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId)).thenReturn(auction())

        assertThrows(IllegalArgumentException::class.java) { useCase.execute(auctionId, UUID.randomUUID()) }

        verify(userRepository, never()).deductBalance(creatorId, 3.0)
    }

    @Test
    fun `should reject when the auction does not exist`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId)).thenReturn(null)

        assertThrows(IllegalArgumentException::class.java) { useCase.execute(auctionId, creatorId) }
    }

    @Test
    fun `should reject when the auction has already finished`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId))
            .thenReturn(auction(startedAt = now.minus(3, ChronoUnit.DAYS)))

        assertThrows(IllegalArgumentException::class.java) { useCase.execute(auctionId, creatorId) }

        verify(userRepository, never()).deductBalance(creatorId, 3.0)
    }

    @Test
    fun `should reject a second boost on the same auction`() {
        `when`(auctionRepository.getByIdForUpdate(auctionId)).thenReturn(auction())
        `when`(userRepository.deductBalance(creatorId, 3.0)).thenReturn(7.0, 4.0)

        useCase.execute(auctionId, creatorId)
        assertThrows(IllegalArgumentException::class.java) { useCase.execute(auctionId, creatorId) }

        verify(auctionRepository).multiplyViewCount(auctionId, 100L)
        assertEquals(1, wallet.saved.size)
    }
}
