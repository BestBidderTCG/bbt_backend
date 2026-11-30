package com.bestbidder.adapter.web.card

import com.bestbidder.adapter.web.card.dto.CreateCardRequest
import com.bestbidder.adapter.web.exception.GlobalExceptionHandler
import com.bestbidder.domain.card.Card
import com.bestbidder.domain.card.CardState
import com.bestbidder.infrastructure.security.AuthenticatedUser
import com.bestbidder.usecase.card.CreateCardUseCase
import com.bestbidder.usecase.card.DeleteCardUseCase
import com.bestbidder.usecase.card.GetCardUseCase
import com.bestbidder.usecase.card.UpdateCardUseCase
import com.bestbidder.usecase.port.FileStoragePort
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.Mockito.any
import org.mockito.Mockito.eq
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Import
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

@WebMvcTest(CardController::class)
@Import(GlobalExceptionHandler::class)
class CardControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockBean
    private lateinit var createCardUseCase: CreateCardUseCase

    @MockBean
    private lateinit var getCardUseCase: GetCardUseCase

    @MockBean
    private lateinit var deleteCardUseCase: DeleteCardUseCase

    @MockBean
    private lateinit var updateCardUseCase: UpdateCardUseCase

    @MockBean
    private lateinit var fileStoragePort: FileStoragePort

    private val userId = UUID.randomUUID()
    private val cardId = UUID.randomUUID()

    private val existingCard =
        Card(
            id = cardId,
            ownerId = userId,
            name = "Rayquaza Original",
            image = "/uploads/old-image.png",
            category = "Pokémon",
            collection = "Evoluciones de Paldea",
            num = 107,
            state = CardState.NEW,
            description = "Descripción vieja",
        )

    @BeforeEach
    fun setUp() {
        setAuthenticatedUser(userId, "user4")
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    private fun setAuthenticatedUser(
        userId: UUID,
        username: String,
    ) {
        val principal = AuthenticatedUser(id = userId, username = username)
        val auth = UsernamePasswordAuthenticationToken(principal, null, emptyList())
        SecurityContextHolder.getContext().authentication = auth
    }

    private fun authToken() =
        UsernamePasswordAuthenticationToken(
            AuthenticatedUser(userId, "user4"),
            null,
            emptyList(),
        )

    private fun jsonPart(json: String) = MockMultipartFile("data", "", "application/json", json.toByteArray())

    private fun imagePart(
        fileName: String = "new-rayquaza.png",
        content: String = "fake-new-image-bytes",
    ) = MockMultipartFile("image", fileName, "image/png", content.toByteArray())

    /** Construye una petición PUT multipart con las partes indicadas. */
    private fun putMultipart(vararg parts: MockMultipartFile) =
        multipart("/api/card/{id}", cardId)
            .apply { parts.forEach { file(it) } }
            .with { req ->
                req.method = "PUT"
                req
            }
            .principal(authToken())

    @Nested
    @DisplayName("POST /api/card/create")
    inner class CreateCardTests {
        @Test
        @DisplayName("Debe retornar 201 Created al crear una carta de forma exitosa")
        @Suppress("LongMethod")
        fun `should return 201 Created when card creation is successful`() {
            val request =
                CreateCardRequest(
                    name = "Rayquaza Gold Star",
                    category = "Pokémon",
                    collection = "Evoluciones de Paldea",
                    num = 107,
                    state = CardState.NEW,
                    description = "Recién graduada PSA 10",
                )
            val mockImageUrl = "/uploads/rayquaza.png"

            `when`(fileStoragePort.store(any(), any())).thenReturn(mockImageUrl)

            val createdCard =
                Card(
                    id = cardId,
                    ownerId = userId,
                    name = request.name,
                    image = mockImageUrl,
                    category = request.category,
                    collection = request.collection,
                    num = request.num,
                    state = request.state,
                    description = request.description,
                )

            `when`(
                createCardUseCase.execute(
                    id = any(),
                    ownerId = eq(userId),
                    name = eq(request.name),
                    image = eq(mockImageUrl),
                    category = eq(request.category),
                    collection = eq(request.collection),
                    num = eq(request.num),
                    state = eq(request.state),
                    description = eq(request.description),
                ),
            ).thenReturn(createdCard)

            mockMvc.perform(
                multipart("/api/card/create")
                    .file(jsonPart(objectMapper.writeValueAsString(request)))
                    .file(imagePart("rayquaza.png", "fake-image-bytes"))
                    .principal(authToken()),
            )
                .andExpect(status().isCreated)
                .andExpect(jsonPath("$.id").value(cardId.toString()))
                .andExpect(jsonPath("$.name").value("Rayquaza Gold Star"))
                .andExpect(jsonPath("$.image").value(mockImageUrl))

            verify(createCardUseCase, times(1)).execute(
                id = any(),
                ownerId = eq(userId),
                name = eq(request.name),
                image = eq(mockImageUrl),
                category = eq(request.category),
                collection = eq(request.collection),
                num = eq(request.num),
                state = eq(request.state),
                description = eq(request.description),
            )
        }

        @Test
        @DisplayName("Debe retornar 400 si la colección no pertenece a la categoría")
        fun `should return 400 when category and collection do not match`() {
            val request =
                CreateCardRequest(
                    name = "Carta inválida",
                    category = "Pokémon",
                    collection = "Colección inventada",
                    num = 1,
                    state = CardState.NEW,
                    description = null,
                )

            mockMvc.perform(
                multipart("/api/card/create")
                    .file(jsonPart(objectMapper.writeValueAsString(request)))
                    .file(imagePart())
                    .principal(authToken()),
            )
                .andExpect(status().isBadRequest)

            verify(fileStoragePort, never()).store(any(), any())
        }
    }

    @Nested
    @DisplayName("GET Endpoints")
    inner class GetCardTests {
        @Test
        @DisplayName("GET /api/card/catalog - Debe retornar 200 OK con el catálogo")
        fun `should return 200 OK with catalog`() {
            mockMvc.perform(get("/api/card/catalog"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$['Pokémon']").isArray)
        }

        @Test
        @DisplayName("GET /api/card/{id} - Debe retornar 200 OK con el detalle de la carta")
        fun `should return 200 OK with card detail`() {
            `when`(getCardUseCase.getById(cardId)).thenReturn(existingCard)

            mockMvc.perform(get("/api/card/{id}", cardId))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.name").value("Rayquaza Original"))
        }

        @Test
        @DisplayName("GET /api/card/{id} - Debe retornar 400 si la carta no existe")
        fun `should return 400 when card does not exist`() {
            `when`(getCardUseCase.getById(cardId)).thenReturn(null)

            mockMvc.perform(get("/api/card/{id}", cardId))
                .andExpect(status().isBadRequest)
        }

        @Test
        @DisplayName("GET /api/card/user/{id} - Debe retornar 200 OK con las cartas del usuario")
        fun `should return 200 OK with cards of a user`() {
            `when`(getCardUseCase.getByOwner(userId)).thenReturn(listOf(existingCard))

            mockMvc.perform(get("/api/card/user/{id}", userId))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Rayquaza Original"))
        }
    }

    @Nested
    @DisplayName("PUT /api/card/{id}")
    inner class UpdateCardTests {
        @BeforeEach
        fun mockExistingCard() {
            `when`(getCardUseCase.getById(cardId)).thenReturn(existingCard)
            // El caso de uso devuelve la carta que recibe, así comprobamos lo que construye el controlador
            `when`(updateCardUseCase.execute(any(), any(), any())).thenAnswer { it.arguments[2] as Card }
        }

        @Test
        @DisplayName("Campos omitidos mantienen el valor existente")
        fun `omitted fields keep existing values`() {
            mockMvc.perform(putMultipart(jsonPart("""{"name":"Nuevo nombre"}""")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.name").value("Nuevo nombre"))
                .andExpect(jsonPath("$.category").value("Pokémon"))
                .andExpect(jsonPath("$.collection").value("Evoluciones de Paldea"))
                .andExpect(jsonPath("$.num").value(107))
                .andExpect(jsonPath("$.state").value(CardState.NEW.name))
                .andExpect(jsonPath("$.description").value("Descripción vieja"))
                .andExpect(jsonPath("$.image").value("/uploads/old-image.png"))

            verify(fileStoragePort, never()).store(any(), any())
        }

        @Test
        @DisplayName("Campo con valor actualiza solo ese campo")
        fun `provided value updates only that field`() {
            mockMvc.perform(putMultipart(jsonPart("""{"state":"${CardState.LIGHT_PLAYED.name}"}""")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.state").value(CardState.LIGHT_PLAYED.name))
                .andExpect(jsonPath("$.name").value("Rayquaza Original"))
                .andExpect(jsonPath("$.num").value(107))
        }

        @Test
        @DisplayName("num null explícito lo borra y el resto se mantiene")
        fun `explicit null clears num and keeps the rest`() {
            mockMvc.perform(putMultipart(jsonPart("""{"num":null,"description":"feito"}""")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.num").doesNotExist())
                .andExpect(jsonPath("$.description").value("feito"))
                .andExpect(jsonPath("$.collection").value("Evoluciones de Paldea"))
                .andExpect(jsonPath("$.name").value("Rayquaza Original"))
        }

        @Test
        @DisplayName("description null explícito la borra")
        fun `explicit null clears description`() {
            mockMvc.perform(putMultipart(jsonPart("""{"description":null}""")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.num").value(107))
        }

        @Test
        @DisplayName("collection null explícito la borra cuando la categoría lo permite")
        fun `explicit null clears collection`() {
            mockMvc.perform(putMultipart(jsonPart("""{"collection":null}""")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.collection").doesNotExist())
                .andExpect(jsonPath("$.category").value("Pokémon"))
        }

        @Test
        @DisplayName("Colección que no pertenece a la categoría existente devuelve 400")
        fun `invalid collection for existing category returns 400`() {
            mockMvc.perform(putMultipart(jsonPart("""{"collection":"Colección inventada"}""")))
                .andExpect(status().isBadRequest)

            verify(updateCardUseCase, never()).execute(any(), any(), any())
        }

        @Test
        @DisplayName("Categoría inexistente devuelve 400")
        fun `invalid category returns 400`() {
            mockMvc.perform(putMultipart(jsonPart("""{"category":"Categoría inventada"}""")))
                .andExpect(status().isBadRequest)

            verify(updateCardUseCase, never()).execute(any(), any(), any())
        }

        @Test
        @DisplayName("Si se envía imagen se guarda y se actualiza la URL")
        fun `new image replaces image url`() {
            val newImageUrl = "/uploads/new-rayquaza.png"
            `when`(fileStoragePort.store(any(), eq(cardId))).thenReturn(newImageUrl)

            mockMvc.perform(putMultipart(jsonPart("""{"name":"Rayquaza Editado"}"""), imagePart()))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.name").value("Rayquaza Editado"))
                .andExpect(jsonPath("$.image").value(newImageUrl))

            verify(fileStoragePort, times(1)).store(any(), eq(cardId))
            verify(updateCardUseCase, times(1)).execute(eq(cardId), eq(userId), any())
        }

        @Test
        @DisplayName("Carta inexistente devuelve 400 y no actualiza nada")
        fun `unknown card returns 400`() {
            `when`(getCardUseCase.getById(cardId)).thenReturn(null)

            mockMvc.perform(putMultipart(jsonPart("""{"name":"Nuevo nombre"}""")))
                .andExpect(status().isBadRequest)

            verify(updateCardUseCase, never()).execute(any(), any(), any())
        }
    }

    @Nested
    @DisplayName("DELETE /api/card/{id}")
    inner class DeleteCardTests {
        @Test
        @DisplayName("Debe retornar 204 No Content al borrar una carta")
        fun `should return 204 No Content when delete is successful`() {
            mockMvc.perform(
                delete("/api/card/{id}", cardId)
                    .principal(authToken()),
            )
                .andExpect(status().isNoContent)

            verify(deleteCardUseCase, times(1)).execute(cardId, userId)
        }
    }
}
