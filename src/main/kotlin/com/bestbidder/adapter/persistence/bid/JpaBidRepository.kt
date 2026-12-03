package com.bestbidder.adapter.persistence.bid

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

@Repository
interface JpaBidRepository : JpaRepository<BidEntity, UUID> {
    fun findFirstByAuctionIdOrderByAmountDesc(auctionId: UUID): BidEntity?

    fun findByAuctionIdOrderByAmountDesc(auctionId: UUID): List<BidEntity>

    @Query(
        """
    SELECT COUNT(b) > 0 FROM BidEntity b
    WHERE b.bidder.id = :bidderId
      AND b.auction.startedAt <= CURRENT_TIMESTAMP
      AND b.auction.endsAt > CURRENT_TIMESTAMP
      AND b.amount = (
          SELECT MAX(b2.amount) FROM BidEntity b2 WHERE b2.auction.id = b.auction.id
      )
    """,
    )
    fun existsHighestBidInActiveAuction(
        @Param("bidderId") bidderId: UUID,
    ): Boolean

    @Query(
        """
    SELECT new com.bestbidder.adapter.persistence.bid.BidderHistoryRow(
        a.id,
        c.name,
        c.image,
        b.amount,
        a.startedAt,
        a.endsAt,
        CASE
            WHEN b.amount = (
                SELECT MAX(b2.amount) FROM BidEntity b2 WHERE b2.auction.id = a.id
            ) THEN true
            ELSE false
        END,
        a.boosted
    )
    FROM BidEntity b
    JOIN b.auction a
    JOIN a.card c
    WHERE b.bidder.id = :bidderId
    ORDER BY b.timestamp DESC
    """,
    )
    fun findBidHistoryByBidderId(
        @Param("bidderId") bidderId: UUID,
    ): List<BidderHistoryRow>

    @Query(
        """
        SELECT new com.bestbidder.adapter.persistence.bid.AuctionHistoryRow(
            b.bidder.id,
            b.bidder.username,
            b.bidder.avatarNum,
            b.amount
        )
        FROM BidEntity b
        WHERE b.auction.id = :auctionId
        ORDER BY b.amount DESC, b.timestamp DESC
        """,
    )
    fun findBidHistoryByAuctionId(
        @Param("auctionId") auctionId: UUID,
    ): List<AuctionHistoryRow>

    @Query(
        """
        SELECT new com.bestbidder.adapter.persistence.bid.HeldBidRow(
            a.id,
            c.name,
            c.image,
            b.amount,
            a.endsAt
        )
        FROM BidEntity b
        JOIN b.auction a
        JOIN a.card c
        WHERE b.bidder.id = :bidderId
          AND a.startedAt <= :now
          AND a.endsAt > :now
          AND b.amount = (
              SELECT MAX(b2.amount) FROM BidEntity b2 WHERE b2.auction.id = a.id
          )
        ORDER BY a.endsAt ASC
        """,
    )
    fun findHeldBidsByBidderId(
        @Param("bidderId") bidderId: UUID,
        @Param("now") now: Instant,
    ): List<HeldBidRow>
}
