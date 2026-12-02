package com.bestbidder.usecase.auction

import com.bestbidder.domain.auction.Auction
import com.bestbidder.domain.bid.Bid
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.domain.wallet.TransactionType
import com.bestbidder.domain.wallet.WalletTransaction
import com.bestbidder.usecase.port.AuctionRepository
import com.bestbidder.usecase.port.CardRepository
import com.bestbidder.usecase.port.UserRepository
import com.bestbidder.usecase.port.WalletTransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Liquida económicamente una subasta con ganador:
 * - Comprador: el importe ya se descontó al pujar (BID_HOLD), así que aquí solo se confirma el gasto
 *   (AUCTION_PURCHASE) y su saldo no cambia.
 * - Vendedor: se le abona el importe de la puja ganadora (AUCTION_SALE).
 * - Carta: pasa a la colección del ganador (cambia su propietario) y deja la del vendedor.
 *
 * Es idempotente: si la subasta ya fue liquidada no vuelve a abonar nada.
 */
@Service
class SettleAuctionUseCase(
    private val auctionRepository: AuctionRepository,
    private val userRepository: UserRepository,
    private val cardRepository: CardRepository,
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

        transferCardToWinner(auction, winner.id)
        return sellerNewBalance
    }

    /**
     * Cambia el propietario de la carta subastada. Se relee de BD (en vez de usar auction.card)
     * para no sobrescribir con datos desfasados cualquier cambio posterior a la carga de la subasta.
     */
    private fun transferCardToWinner(
        auction: Auction,
        winnerId: UUID,
    ) {
        val card =
            checkNotNull(cardRepository.getById(auction.card.id)) {
                "La carta ${auction.card.id} de la subasta ${auction.id} ya no existe"
            }
        if (card.ownerId != winnerId) {
            cardRepository.save(card.copy(ownerId = winnerId))
        }
    }
}
