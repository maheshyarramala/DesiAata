package com.example.domain.tutorial

import com.example.core.common.IoDispatcher
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TutorialRepository @Inject constructor(
    private val preferencesDataSource: PreferencesDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observeAllProgress(): Flow<Map<GameId, TutorialProgress>> =
        preferencesDataSource.observeTutorialProgressRaw().map { rawMap ->
            GameId.entries.associateWith { gameId ->
                TutorialProgress.decode(gameId, rawMap[gameId.stableKey])
            }
        }

    fun observeProgress(gameId: GameId): Flow<TutorialProgress> =
        preferencesDataSource.observeTutorialProgressRaw().map { rawMap ->
            TutorialProgress.decode(gameId, rawMap[gameId.stableKey])
        }

    suspend fun saveProgress(
        gameId: GameId,
        status: TutorialStatus,
        lastCompletedStep: Int
    ) {
        withContext(ioDispatcher) {
            val encoded = TutorialProgress(gameId, status, lastCompletedStep).encode()
            preferencesDataSource.setTutorialProgressRaw(gameId.stableKey, encoded)
        }
    }

    suspend fun resetProgress(gameId: GameId) {
        saveProgress(gameId, TutorialStatus.NOT_STARTED, 0)
    }
}
