package com.example.data.game

import com.example.core.common.IoDispatcher
import com.example.core.database.dao.GameDao
import com.example.core.database.entity.GameEntity
import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.domain.game.GameRegistry
import com.example.domain.game.GameRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalGameRepository @Inject constructor(
    private val gameDao: GameDao,
    private val gameRegistry: GameRegistry,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : GameRepository {

    override suspend fun ensureCatalogSeeded() {
        withContext(ioDispatcher) {
            val entities = gameRegistry.getAllGames().map { it.toEntity() }
            gameDao.insertGames(entities)
        }
    }

    override fun observeAllGames(): Flow<List<GameDefinition>> =
        gameDao.observeAllGames().map { entities ->
            if (entities.isEmpty()) {
                gameRegistry.getAllGames()
            } else {
                entities.mapNotNull { it.toDomainOrNull() }
            }
        }

    override fun observeFeaturedGame(): Flow<GameDefinition> =
        gameDao.observeFeaturedGame().map { entity ->
            entity?.toDomainOrNull() ?: gameRegistry.getFeaturedGame()
        }

    override fun observeGame(gameId: GameId): Flow<GameDefinition?> =
        gameDao.observeGame(gameId.stableKey).map { entity ->
            entity?.toDomainOrNull() ?: gameRegistry.getGameById(gameId)
        }

    override fun filterGames(
        query: String,
        category: GameCategory?
    ): Flow<List<GameDefinition>> =
        observeAllGames().map { games ->
            val trimmed = query.trim().lowercase()
            games.filter { game ->
                val matchesCategory = category == null || game.category == category
                val matchesQuery = trimmed.isEmpty() ||
                    game.displayName.lowercase().contains(trimmed) ||
                    game.shortDescription.lowercase().contains(trimmed) ||
                    game.traditionalOrigin.lowercase().contains(trimmed)
                matchesCategory && matchesQuery
            }
        }
}

fun GameDefinition.toEntity(): GameEntity = GameEntity(
    gameId = id.stableKey,
    displayName = displayName,
    traditionalOrigin = traditionalOrigin,
    shortDescription = shortDescription,
    detailedDescription = detailedDescription,
    minPlayers = minPlayers,
    maxPlayers = maxPlayers,
    playerCountLabel = playerCountLabel,
    category = category.name,
    artworkId = artworkId,
    rulesetId = rulesetId,
    availabilityStatus = availabilityStatus.name,
    offlineSupported = offlineSupported,
    aiSupportStatus = aiSupportStatus.name,
    version = version,
    implementationOrder = implementationOrder,
    isFeatured = isFeatured
)

fun GameEntity.toDomainOrNull(): GameDefinition? {
    val parsedId = GameId.fromKey(gameId) ?: return null
    val parsedCategory = GameCategory.entries.firstOrNull { it.name == category }
        ?: GameCategory.CLASSIC_BOARD
    val parsedAvailability = GameAvailabilityStatus.entries.firstOrNull { it.name == availabilityStatus }
        ?: GameAvailabilityStatus.PLANNED
    val parsedAi = AiSupportStatus.entries.firstOrNull { it.name == aiSupportStatus }
        ?: AiSupportStatus.PLANNED_BASIC
    return GameDefinition(
        id = parsedId,
        displayName = displayName,
        traditionalOrigin = traditionalOrigin,
        shortDescription = shortDescription,
        detailedDescription = detailedDescription,
        minPlayers = minPlayers,
        maxPlayers = maxPlayers,
        playerCountLabel = playerCountLabel,
        category = parsedCategory,
        artworkId = artworkId,
        rulesetId = rulesetId,
        availabilityStatus = parsedAvailability,
        offlineSupported = offlineSupported,
        aiSupportStatus = parsedAi,
        version = version,
        isFeatured = isFeatured,
        implementationOrder = implementationOrder
    )
}
