package com.bestbidder.usecase.auction

import com.bestbidder.domain.auction.Auction
import com.bestbidder.domain.bid.Bid
import com.bestbidder.domain.card.Card
import com.bestbidder.domain.card.CardState
import com.bestbidder.domain.user.User
import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import com.bestbidder.usecase.port.AuctionRepository
import com.bestbidder.usecase.port.CardRepository
import com.bestbidder.usecase.port.UserRepository
import com.bestbidder.usecase.port.WalletTransactionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

class SettleAuctionUseCaseTest {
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
    private val cardRepository: CardRepository = mock(CardRepository::class.java)
    private val wallet = InMemoryWalletTransactions()
    private val useCase = SettleAuctionUseCase(auctionRepository, userRepository, cardRepository, wallet)

    private val auctionId = UUID.randomUUID()
    private val creatorId = UUID.randomUUID()
    private val winnerId = UUID.randomUUID()
    private val auction =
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
            startedAt = Instant.now().truncatedTo(ChronoUnit.MINUTES).minus(1, ChronoUnit.DAYS),
            durationInDays = 1,
        )
    private val winningBid =
        Bid(auctionId = auctionId, bidderId = winnerId, bidderUsername = "carlos", amount = 5.0)
    private val winner =
        User(
            id = winnerId,
            email = "carlos@test.com",
            passwordHash = "hash",
            username = "carlos",
            description = null,
            avatarNum = null,
            balance = 20.0,
        )

    @Test
    @DisplayName("Abona al vendedor el importe ganador y registra la compra del ganador sin tocar su saldo")
    fun `should credit seller and record purchase for winner`() {
        `when`(userRepository.findById(winnerId)).thenReturn(winner)
        `when`(userRepository.addBalance(creatorId, 5.0)).thenReturn(105.0)
        `when`(cardRepository.getById(auction.card.id)).thenReturn(auction.card)

        val sellerBalance = useCase.execute(auction, winningBid)

        assertEquals(105.0, sellerBalance)
        verify(userRepository, times(1)).addBalance(creatorId, 5.0)
        // El comprador ya pagó al pujar (BID_HOLD): no se le vuelve a descontar nada
        verify(userRepository, never()).deductBalance(winnerId, 5.0)
        assertEquals(2, wallet.saved.size)

        val purchase = wallet.saved.single { it.type == TransactionType.AUCTION_PURCHASE }
        assertEquals(winnerId, purchase.userId)
        assertEquals(5.0, purchase.amount)
        assertEquals(20.0, purchase.balanceAfter)
        assertEquals(auctionId, purchase.referenceId)

        val sale = wallet.saved.single { it.type == TransactionType.AUCTION_SALE }
        assertEquals(creatorId, sale.userId)
        assertEquals(5.0, sale.amount)
        assertEquals(105.0, sale.balanceAfter)
        assertEquals(auctionId, sale.referenceId)

        // La carta pasa a ser del ganador
        verify(cardRepository, times(1)).save(auction.card.copy(ownerId = winnerId))
    }

    @Test
    @DisplayName("Falla (y hace rollback) si la carta subastada ya no existe")
    fun `should fail when card no longer exists`() {
        `when`(userRepository.findById(winnerId)).thenReturn(winner)
        `when`(userRepository.addBalance(creatorId, 5.0)).thenReturn(105.0)
        `when`(cardRepository.getById(auction.card.id)).thenReturn(null)

        assertThrows(IllegalStateException::class.java) { useCase.execute(auction, winningBid) }
    }

    @Test
    @DisplayName("Es idempotente: si la subasta ya estaba liquidada no abona ni registra nada")
    fun `should do nothing when auction is already settled`() {
        wallet.save(
            WalletTransaction(
                userId = creatorId,
                type = TransactionType.AUCTION_SALE,
                amount = 5.0,
                balanceAfter = 105.0,
                referenceId = auctionId,
                description = "Venta",
            ),
        )

        assertNull(useCase.execute(auction, winningBid))

        verify(userRepository, never()).addBalance(creatorId, 5.0)
        verify(cardRepository, never()).save(auction.card.copy(ownerId = winnerId))
        assertTrue(wallet.saved.none { it.type == TransactionType.AUCTION_PURCHASE })
        assertEquals(1, wallet.saved.size)
    }
}
