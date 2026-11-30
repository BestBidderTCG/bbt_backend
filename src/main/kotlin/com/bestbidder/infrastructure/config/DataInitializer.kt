package com.bestbidder.infrastructure.config

import com.bestbidder.adapter.persistence.auction.AuctionEntity
import com.bestbidder.adapter.persistence.auction.JpaAuctionRepository
import com.bestbidder.adapter.persistence.card.CardEntity
import com.bestbidder.adapter.persistence.card.JpaCardRepository
import com.bestbidder.adapter.persistence.paymentcard.PaymentCardEntity
import com.bestbidder.adapter.persistence.user.JpaUserRepository
import com.bestbidder.adapter.persistence.user.UserEntity
import com.bestbidder.domain.card.CardState
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

private const val CLOUDINARY_BASE = "https://res.cloudinary.com/ee6azugw/image/upload/bestbidder"
private const val INITIAL_BALANCE = 1000.0
private const val CARD_EXPIRY_YEAR = 2030
private const val CARD_EXPIRY_MONTH = 12

@Configuration
class DataInitializer(
    private val userRepository: JpaUserRepository,
    private val cardRepository: JpaCardRepository,
    private val auctionRepository: JpaAuctionRepository,
    private val passwordEncoder: PasswordEncoder,
) : CommandLineRunner {
    private fun cardImageUrl(id: String): String = "$CLOUDINARY_BASE/$id.jpg"

    @Suppress("LongParameterList")
    private fun auction(
        creator: UserEntity,
        card: CardEntity,
        description: String,
        minPrize: Double,
        startedAt: Instant,
        durationInDays: Int,
        viewCount: Long,
    ) = AuctionEntity(
        creator = creator,
        card = card,
        description = description,
        minPrize = minPrize,
        startedAt = startedAt,
        durationInDays = durationInDays,
        endsAt = startedAt.plus(durationInDays.toLong(), ChronoUnit.DAYS),
        viewCount = viewCount,
    )

    private fun Map<UUID, CardEntity>.byId(id: String): CardEntity = getValue(UUID.fromString(id))

    /**
     * Subastas de ejemplo relativas al momento de arranque (datos de prueba, de ahí los números literales).
     * Todas las fechas van alineadas a la hora en punto (múltiplo de 15 min), como exige el scheduler.
     * Las cartas Jinx, Sett y Teemo se dejan libres para poder crear subastas a mano.
     */
    private fun sampleAuctions(
        savedUser1: UserEntity,
        savedUser2: UserEntity,
        savedUser3: UserEntity,
        cards: Map<UUID, CardEntity>,
    ): List<AuctionEntity> {
        val base = Instant.now().truncatedTo(ChronoUnit.HOURS)
        return inProgressAuctions(savedUser1, savedUser2, savedUser3, cards, base) +
            upcomingAuctions(savedUser2, savedUser3, cards, base)
    }

    // En curso: tres terminan esta semana y Black Lotus la semana que viene
    @Suppress("MagicNumber")
    private fun inProgressAuctions(
        savedUser1: UserEntity,
        savedUser2: UserEntity,
        savedUser3: UserEntity,
        cards: Map<UUID, CardEntity>,
        base: Instant,
    ): List<AuctionEntity> =
        listOf(
            auction(
                savedUser1,
                cards.byId("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                "Charizard ex de Pokémon 151, listo para tu colección.",
                50.0,
                base.minus(1, ChronoUnit.DAYS),
                3,
                120,
            ),
            auction(
                savedUser2,
                cards.byId("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                "Pikachu ex de Surging Sparks en casi perfecto estado.",
                20.0,
                base.minus(12, ChronoUnit.HOURS),
                2,
                45,
            ),
            auction(
                savedUser3,
                cards.byId("77777777-7777-7777-7777-777777777777"),
                "Umbreon ex con pliegues, ideal para jugar.",
                5.0,
                base.minus(2, ChronoUnit.HOURS),
                5,
                10,
            ),
            auction(
                savedUser1,
                cards.byId("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                "Black Lotus, la joya de la Lista Reservada.",
                300.0,
                base,
                7,
                300,
            ),
        )

    // Próximas: empiezan la semana que viene
    @Suppress("MagicNumber")
    private fun upcomingAuctions(
        savedUser2: UserEntity,
        savedUser3: UserEntity,
        cards: Map<UUID, CardEntity>,
        base: Instant,
    ): List<AuctionEntity> =
        listOf(
            auction(
                savedUser2,
                cards.byId("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"),
                "Mox Diamond del Ciclo de Urza.",
                150.0,
                base.plus(3, ChronoUnit.DAYS),
                4,
                0,
            ),
            auction(
                savedUser3,
                cards.byId("88888888-8888-8888-8888-888888888888"),
                "Ancestral Recall del Power 9 en buen estado jugable.",
                200.0,
                base.plus(7, ChronoUnit.DAYS),
                5,
                0,
            ),
        )

    override fun run(vararg args: String?) {
        if (userRepository.count() == 0L) {
            val user1 =
                UserEntity(
                    id = UUID.fromString("11111111-1111-1111-1111-111111111111"),
                    username = "user1",
                    email = "user1@example.com",
                    passwordHash = passwordEncoder.encode("user11"),
                    description = "Coleccionista principal",
                    avatarNum = 1,
                    balance = INITIAL_BALANCE,
                )
            user1.paymentCard =
                PaymentCardEntity(
                    id = UUID.fromString("c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1"),
                    user = user1,
                    holderName = "User One",
                    last4 = "4242",
                    expiryMonth = CARD_EXPIRY_MONTH,
                    expiryYear = CARD_EXPIRY_YEAR,
                )

            val user2 =
                UserEntity(
                    id = UUID.fromString("22222222-2222-2222-2222-222222222222"),
                    username = "user2",
                    email = "user2@example.com",
                    passwordHash = passwordEncoder.encode("user22"),
                    description = "Pujador habitual",
                    avatarNum = 2,
                    balance = INITIAL_BALANCE,
                )
            user2.paymentCard =
                PaymentCardEntity(
                    id = UUID.fromString("c2c2c2c2-c2c2-c2c2-c2c2-c2c2c2c2c2c2"),
                    user = user2,
                    holderName = "User Two",
                    last4 = "1111",
                    expiryMonth = CARD_EXPIRY_MONTH,
                    expiryYear = CARD_EXPIRY_YEAR,
                )

            val user3 =
                UserEntity(
                    id = UUID.fromString("33333333-3333-3333-3333-333333333333"),
                    username = "user3",
                    email = "user3@example.com",
                    passwordHash = passwordEncoder.encode("user33"),
                    description = "Vendedor TCG",
                    avatarNum = 3,
                )

            val savedUser1 = userRepository.save(user1)
            val savedUser2 = userRepository.save(user2)
            val savedUser3 = userRepository.save(user3)

            val cards =
                listOf(
                    CardEntity(
                        id = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                        owner = savedUser1,
                        name = "Charizard ex",
                        image = cardImageUrl("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                        category = "Pokémon",
                        collection = "Pokémon 151",
                        num = 6,
                        state = CardState.NEAR_MINT,
                        description = "Carta mítica en excelente estado.",
                    ),
                    CardEntity(
                        id = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                        owner = savedUser1,
                        name = "Black Lotus",
                        image = cardImageUrl("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                        category = "Magic",
                        collection = "Alpha / Beta / Unlimited",
                        num = 232,
                        state = CardState.GOOD,
                        description = "Joya de la Lista Reservada con ligero desgaste en los bordes.",
                    ),
                    CardEntity(
                        id = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                        owner = savedUser1,
                        name = "Jinx - Loose Cannon",
                        image = cardImageUrl("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                        category = "Riftbound",
                        collection = "Riftbound: Origins",
                        num = 301,
                        state = CardState.NEW,
                        description =
                            "Al inicio de tu fase inicial, roba 1 carta si tienes " +
                                "una o menos cartas en tu mano.",
                    ),
                    CardEntity(
                        id = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                        owner = savedUser2,
                        name = "Pikachu ex",
                        image = cardImageUrl("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                        category = "Pokémon",
                        collection = "Surging Sparks",
                        num = 238,
                        state = CardState.NEAR_MINT,
                        description =
                            "Habilidad Corazón Resuelto: si tiene todos sus PS y quedaría " +
                                "Fuera de Combate, conserva 10 PS. Rayo Topacio: 300 de daño.",
                    ),
                    CardEntity(
                        id = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"),
                        owner = savedUser2,
                        name = "Mox Diamond",
                        image = cardImageUrl("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"),
                        category = "Magic",
                        collection = "Ciclo de Urza (1998-1999)",
                        num = 138,
                        state = CardState.LIGHT_PLAYED,
                        description =
                            "Al entrar al campo, descarta una tierra o sacrifícalo. " +
                                "Girar: añade un maná de cualquier color a tu reserva.",
                    ),
                    CardEntity(
                        id = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"),
                        owner = savedUser2,
                        name = "Sett - The Boss",
                        image = cardImageUrl("ffffffff-ffff-ffff-ffff-ffffffffffff"),
                        category = "Riftbound",
                        collection = "Riftbound: Origins",
                        num = 310,
                        state = CardState.GOOD,
                        description =
                            "Cuando una unidad potenciada que controlas vaya a morir, " +
                                "puedes agotarme para devolverla agotada a tu base.",
                    ),
                    CardEntity(
                        id = UUID.fromString("77777777-7777-7777-7777-777777777777"),
                        owner = savedUser3,
                        name = "Umbreon ex",
                        image = cardImageUrl("77777777-7777-7777-7777-777777777777"),
                        category = "Pokémon",
                        collection = "Destinos de Paldea",
                        num = 17,
                        state = CardState.POOR,
                        description = "Con pliegues visibles en la parte posterior.",
                    ),
                    CardEntity(
                        id = UUID.fromString("88888888-8888-8888-8888-888888888888"),
                        owner = savedUser3,
                        name = "Ancestral Recall",
                        image = cardImageUrl("88888888-8888-8888-8888-888888888888"),
                        category = "Magic",
                        collection = "Alpha / Beta / Unlimited",
                        num = 48,
                        state = CardState.LIGHT_PLAYED,
                        description = "Carta histórica del Power 9 en buen estado jugable.",
                    ),
                    CardEntity(
                        id = UUID.fromString("99999999-9999-9999-9999-999999999999"),
                        owner = savedUser3,
                        name = "Teemo - Swift Scout",
                        image = cardImageUrl("99999999-9999-9999-9999-999999999999"),
                        category = "Riftbound",
                        collection = "Riftbound: Origins",
                        num = 307,
                        state = CardState.NEAR_MINT,
                        description =
                            "Puedes pagar 1 para ocultar una carta con Oculto. " +
                                "Agotar: devuelve una unidad Teemo que controles a tu mano.",
                    ),
                )

            val savedCards = cardRepository.saveAll(cards).associateBy { it.id }

            auctionRepository.saveAll(sampleAuctions(savedUser1, savedUser2, savedUser3, savedCards))
        }
    }
}
