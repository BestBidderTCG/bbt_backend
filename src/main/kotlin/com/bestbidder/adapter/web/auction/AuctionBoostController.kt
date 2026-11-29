package com.bestbidder.adapter.web.auction

import com.bestbidder.adapter.web.wallet.dto.WalletTransactionResponse
import com.bestbidder.infrastructure.security.AuthenticatedUser
import com.bestbidder.usecase.auction.BoostAuctionUseCase
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/auction")
class AuctionBoostController(
    private val boostAuctionUseCase: BoostAuctionUseCase,
) {
    /**
     * Potencia una subasta propia: cuesta 3 € y multiplica por 100 sus vistas.
     * Devuelve la transacción AUCTION_BOOST (con el saldo restante en `balanceAfter`).
     */
    @PostMapping("/{id}/boost")
    fun boost(
        @PathVariable id: UUID,
        @AuthenticationPrincipal principal: AuthenticatedUser,
    ): ResponseEntity<WalletTransactionResponse> {
        val transaction = boostAuctionUseCase.execute(auctionId = id, userId = principal.id)
        return ResponseEntity.status(HttpStatus.CREATED).body(WalletTransactionResponse.fromDomain(transaction))
    }
}
