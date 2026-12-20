package com.example.feature.achievements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.PlayerProfile
import com.example.domain.achievements.AchievementCategory
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.PlayerAchievement
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AchievementsUiState(
    val activePlayer: PlayerProfile? = null,
    val selectedCategory: AchievementCategory? = null,
    val showUnlockedOnly: Boolean = false,
    val allAchievements: List<PlayerAchievement> = emptyList(),
    val filteredAchievements: List<PlayerAchievement> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AchievementsViewModel @Inject constructor(
    playerRepository: PlayerRepository,
    private val achievementRepository: AchievementRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<AchievementCategory?>(null)
    private val showUnlockedOnly = MutableStateFlow(false)

    private val activePlayerFlow = playerRepository.observeActivePlayer()
    private val achievementsFlow = activePlayerFlow.flatMapLatest { player ->
        achievementRepository.observeAchievementsForPlayer(player.playerId)
    }

    val uiState: StateFlow<AchievementsUiState> = combine(
        activePlayerFlow,
        achievementsFlow,
        selectedCategory,
        showUnlockedOnly
    ) { player, achievements, category, unlockedOnly ->
        val filtered = achievements.filter { item ->
            val matchesCategory = category == null || item.definition.category == category
            val matchesUnlocked = !unlockedOnly || item.isUnlocked
            matchesCategory && matchesUnlocked
        }.sortedWith(
            compareByDescending<PlayerAchievement> { it.isUnlocked }
                .thenByDescending { it.progressFraction }
        )

        AchievementsUiState(
            activePlayer = player,
            selectedCategory = category,
            showUnlockedOnly = unlockedOnly,
            allAchievements = achievements,
            filteredAchievements = filtered,
            unlockedCount = achievements.count { it.isUnlocked },
            totalCount = achievements.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementsUiState()
    )

    fun selectCategory(category: AchievementCategory?) {
        selectedCategory.value = category
    }

    fun toggleUnlockedOnly(onlyUnlocked: Boolean) {
        showUnlockedOnly.value = onlyUnlocked
    }
}
