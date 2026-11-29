package com.bestbidder.usecase.auction

import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import com.bestbidder.domain.wallet.exceptions.InsufficientBalanceException
import com.bestbidder.usecase.port.AuctionRepository
import com.bestbidder.usecase.port.UserRepository
import com.bestbidder.usecase.port.WalletTransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Potencia una subasta: cobra [BOOST_PRICE] € al creador y multiplica por [VIEW_MULTIPLIER]
 * las vistas de la subasta para que suba en el orden por popularidad.
 */
@Service
class BoostAuctionUseCase(
    private val auctionRepository: AuctionRepository,
    private val userRepository: UserRepository,
    private val walletTransactionRepository: WalletTransactionRepository,
) {
    @Transactional
    fun execute(
        auctionId: UUID,
        userId: UUID,
    ): WalletTransaction {
        val auction = auctionRepository.getByIdForUpdate(auctionId)
        requireNotNull(auction) { "La subasta no existe" }

        require(auction.creatorId == userId) { "Solo el creador puede potenciar su subasta" }
        require(auction.isPendingOrActive()) { "Solo se pueden potenciar subastas que no han terminado" }
        require(!walletTransactionRepository.existsByReferenceIdAndType(auction.id, TransactionType.AUCTION_BOOST)) {
            "Esta subasta ya está potenciada"
        }

        val newBalance =
            userRepository.deductBalance(userId, BOOST_PRICE)
                ?: throw InsufficientBalanceException(
                    "Saldo insuficiente para potenciar la subasta (precio: $BOOST_PRICE €)",
                )

        auctionRepository.multiplyViewCount(auction.id, VIEW_MULTIPLIER)

        return walletTransactionRepository.save(
            WalletTransaction(
                userId = userId,
                type = TransactionType.AUCTION_BOOST,
                amount = BOOST_PRICE,
                balanceAfter = newBalance,
                referenceId = auction.id,
                description = "Potenciar subasta de ${auction.card.name}",
            ),
        )
    }

    companion object {
        const val BOOST_PRICE = 3.0
        const val VIEW_MULTIPLIER = 100L
    }
}
