package com.bestbidder.usecase.auction

import com.bestbidder.domain.auction.Auction
import com.bestbidder.domain.bid.Bid
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import com.bestbidder.usecase.port.AuctionRepository
import com.bestbidder.usecase.port.UserRepository
import com.bestbidder.usecase.port.WalletTransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Liquida económicamente una subasta con ganador:
 * - Comprador: el importe ya se descontó al pujar (BID_HOLD), así que aquí solo se confirma el gasto
 *   (AUCTION_PURCHASE) y su saldo no cambia.
 * - Vendedor: se le abona el importe de la puja ganadora (AUCTION_SALE).
 *
 * Es idempotente: si la subasta ya fue liquidada no vuelve a abonar nada.
 */
@Service
class SettleAuctionUseCase(
    private val auctionRepository: AuctionRepository,
    private val userRepository: UserRepository,
    private val walletTransactionRepository: WalletTransactionRepository,
) {
    /**
     * @return nuevo saldo del vendedor, o null si la subasta ya estaba liquidada.
     */
    @Transactional
    fun execute(
        auction: Auction,
        winningBid: Bid,
    ): Double? {
        // Bloqueo de la subasta: serializa ejecuciones concurrentes antes de comprobar la idempotencia
        auctionRepository.getByIdForUpdate(auction.id)
        if (walletTransactionRepository.existsByReferenceIdAndType(auction.id, TransactionType.AUCTION_SALE)) {
            return null
        }

        val winner =
            userRepository.findById(winningBid.bidderId)
                ?: throw UserNotFoundException(winningBid.bidderId)
        walletTransactionRepository.save(
            WalletTransaction(
                userId = winner.id,
                type = TransactionType.AUCTION_PURCHASE,
                amount = winningBid.amount,
                balanceAfter = winner.balance,
                referenceId = auction.id,
                description = "Compra de ${auction.card.name} en subasta",
            ),
        )

        val sellerNewBalance = userRepository.addBalance(auction.creatorId, winningBid.amount)
        walletTransactionRepository.save(
            WalletTransaction(
                userId = auction.creatorId,
                type = TransactionType.AUCTION_SALE,
                amount = winningBid.amount,
                balanceAfter = sellerNewBalance,
                referenceId = auction.id,
                description = "Venta de ${auction.card.name} en subasta",
            ),
        )
        return sellerNewBalance
    }
}
